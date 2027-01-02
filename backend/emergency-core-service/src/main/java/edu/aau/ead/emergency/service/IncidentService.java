package edu.aau.ead.emergency.service;

import edu.aau.ead.emergency.dto.*;
import edu.aau.ead.emergency.entity.*;
import edu.aau.ead.emergency.exception.InvalidStateTransitionException;
import edu.aau.ead.emergency.exception.ResourceNotFoundException;
import edu.aau.ead.emergency.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentService {

    private static final Map<IncidentStatus, Set<IncidentStatus>> ALLOWED_TRANSITIONS = buildAllowedTransitions();
    private static final Set<IncidentStatus> REVIEW_TARGETS = EnumSet.of(
            IncidentStatus.UNDER_REVIEW,
            IncidentStatus.APPROVED,
            IncidentStatus.REJECTED,
            IncidentStatus.CANCELLED
    );

    private final IncidentRepository incidentRepository;
    private final IncidentHistoryRepository historyRepository;
    private final AssignmentRepository assignmentRepository;

    @Transactional
    public IncidentResponse create(CreateIncidentRequest request, UUID reporterId) {
        Incident incident = Incident.builder()
                .reporterId(reporterId)
                .category(request.category())
                .title(request.title().trim())
                .description(request.description().trim())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .locationDescription(request.locationDescription() != null ? request.locationDescription().trim() : null)
                .priority(request.priority() != null ? request.priority() : IncidentPriority.MEDIUM)
                .status(IncidentStatus.SUBMITTED)
                .build();

        Incident saved = incidentRepository.save(incident);
        recordHistory(saved, reporterId, "CREATED", null, IncidentStatus.SUBMITTED, "Incident submitted by citizen");
        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> listMine(UUID reporterId, Pageable pageable) {
        return incidentRepository.findByReporterId(reporterId, pageable).map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> listAll(
            IncidentStatus status,
            IncidentPriority priority,
            IncidentCategory category,
            String query,
            Pageable pageable
    ) {
        return incidentRepository
                .findAll(IncidentSpecifications.withFilters(status, priority, category, query), pageable)
                .map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public IncidentResponse getById(UUID id, UUID callerId, String role) {
        Incident incident = findIncidentOrThrow(id);
        enforceReadAccess(incident, callerId, role);
        return IncidentResponse.from(incident);
    }

    @Transactional
    public IncidentResponse review(UUID id, ReviewIncidentRequest request, UUID dispatcherId) {
        Incident incident = findIncidentOrThrow(id);
        IncidentStatus oldStatus = incident.getStatus();
        IncidentStatus target = request.targetStatus();

        if (!REVIEW_TARGETS.contains(target)) {
            throw new InvalidStateTransitionException(
                    "Status " + target + " cannot be set via review endpoint; use assignment or resolve workflow"
            );
        }
        validateTransition(oldStatus, target);

        incident.setStatus(target);
        incident.setReviewedBy(dispatcherId);
        if (request.priority() != null) {
            incident.setPriority(request.priority());
        }

        Incident saved = incidentRepository.save(incident);
        recordHistory(saved, dispatcherId, "REVIEWED", oldStatus, target, request.note());
        return IncidentResponse.from(saved);
    }

    @Transactional
    public IncidentResponse resolve(UUID id, UUID dispatcherId, String note) {
        Incident incident = findIncidentOrThrow(id);
        IncidentStatus oldStatus = incident.getStatus();
        validateTransition(oldStatus, IncidentStatus.RESOLVED);

        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolvedAt(Instant.now());

        Incident saved = incidentRepository.save(incident);
        recordHistory(saved, dispatcherId, "RESOLVED", oldStatus, IncidentStatus.RESOLVED, note);
        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<IncidentHistoryResponse> getHistory(UUID id, UUID callerId, String role) {
        Incident incident = findIncidentOrThrow(id);
        enforceReadAccess(incident, callerId, role);
        return historyRepository.findByIncidentIdOrderByCreatedAtAsc(id)
                .stream()
                .map(IncidentHistoryResponse::from)
                .toList();
    }

    public void validateTransition(IncidentStatus current, IncidentStatus target) {
        Set<IncidentStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(IncidentStatus.class));
        if (!allowed.contains(target)) {
            throw new InvalidStateTransitionException(
                    "Cannot transition incident from " + current + " to " + target
            );
        }
    }

    public void recordHistory(
            Incident incident,
            UUID actorId,
            String action,
            IncidentStatus oldStatus,
            IncidentStatus newStatus,
            String note
    ) {
        historyRepository.save(IncidentHistory.builder()
                .incident(incident)
                .actorId(actorId)
                .action(action)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .note(note)
                .build());
    }

    private Incident findIncidentOrThrow(UUID id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + id));
    }

    private void enforceReadAccess(Incident incident, UUID callerId, String role) {
        if ("ADMIN".equals(role) || "DISPATCHER".equals(role)) {
            return;
        }
        if ("CITIZEN".equals(role) && incident.getReporterId().equals(callerId)) {
            return;
        }
        if ("RESPONDER".equals(role)) {
            boolean assignedToCaller = assignmentRepository.findByIncidentIdOrderByAssignedAtDesc(incident.getId())
                    .stream()
                    .anyMatch(a -> callerId.equals(a.getTeam().getResponderUserId()));
            if (assignedToCaller) {
                return;
            }
        }
        throw new AccessDeniedException("Caller does not have access to this incident");
    }

    private static Map<IncidentStatus, Set<IncidentStatus>> buildAllowedTransitions() {
        Map<IncidentStatus, Set<IncidentStatus>> map = new EnumMap<>(IncidentStatus.class);
        map.put(IncidentStatus.SUBMITTED, EnumSet.of(IncidentStatus.UNDER_REVIEW, IncidentStatus.CANCELLED));
        map.put(IncidentStatus.UNDER_REVIEW, EnumSet.of(IncidentStatus.APPROVED, IncidentStatus.REJECTED));
        map.put(IncidentStatus.APPROVED, EnumSet.of(IncidentStatus.DISPATCHED, IncidentStatus.CANCELLED));
        map.put(IncidentStatus.DISPATCHED, EnumSet.of(IncidentStatus.IN_PROGRESS, IncidentStatus.CANCELLED));
        map.put(IncidentStatus.IN_PROGRESS, EnumSet.of(IncidentStatus.RESOLVED));
        map.put(IncidentStatus.RESOLVED, EnumSet.noneOf(IncidentStatus.class));
        map.put(IncidentStatus.REJECTED, EnumSet.noneOf(IncidentStatus.class));
        map.put(IncidentStatus.CANCELLED, EnumSet.noneOf(IncidentStatus.class));
        return map;
    }

    private final ResponseTeamRepository teamRepository;

    @Transactional(readOnly = true)
    public IncidentStatsResponse getStats() {
        Map<IncidentStatus, Long> byStatus = new EnumMap<>(IncidentStatus.class);
        for (IncidentStatus status : IncidentStatus.values()) {
            byStatus.put(status, incidentRepository.countByStatus(status));
        }
        long total = incidentRepository.count();
        long availableTeams = teamRepository.findByActiveTrueAndAvailability(TeamAvailability.AVAILABLE).size();
        return new IncidentStatsResponse(total, byStatus, availableTeams);
    }
}