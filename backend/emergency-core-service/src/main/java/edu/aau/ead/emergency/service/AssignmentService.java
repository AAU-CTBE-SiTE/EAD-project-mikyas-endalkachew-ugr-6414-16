package edu.aau.ead.emergency.service;

import edu.aau.ead.emergency.dto.AssignmentHistoryResponse;
import edu.aau.ead.emergency.dto.AssignmentResponse;
import edu.aau.ead.emergency.dto.CreateAssignmentRequest;
import edu.aau.ead.emergency.dto.UpdateAssignmentStatusRequest;
import edu.aau.ead.emergency.entity.Assignment;
import edu.aau.ead.emergency.entity.AssignmentHistory;
import edu.aau.ead.emergency.entity.AssignmentStatus;
import edu.aau.ead.emergency.entity.Incident;
import edu.aau.ead.emergency.entity.IncidentStatus;
import edu.aau.ead.emergency.entity.ResponseTeam;
import edu.aau.ead.emergency.entity.TeamAvailability;
import edu.aau.ead.emergency.exception.ConflictException;
import edu.aau.ead.emergency.exception.InvalidStateTransitionException;
import edu.aau.ead.emergency.exception.ResourceNotFoundException;
import edu.aau.ead.emergency.repository.AssignmentHistoryRepository;
import edu.aau.ead.emergency.repository.AssignmentRepository;
import edu.aau.ead.emergency.repository.IncidentRepository;
import edu.aau.ead.emergency.repository.ResponseTeamRepository;
import lombok.RequiredArgsConstructor;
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
public class AssignmentService {

    private static final Set<AssignmentStatus> ACTIVE_STATUSES = EnumSet.of(
            AssignmentStatus.ASSIGNED,
            AssignmentStatus.ACCEPTED,
            AssignmentStatus.EN_ROUTE,
            AssignmentStatus.ARRIVED
    );

    private static final Map<AssignmentStatus, Set<AssignmentStatus>> ALLOWED_TRANSITIONS = buildAllowedTransitions();

    private final AssignmentRepository assignmentRepository;
    private final AssignmentHistoryRepository assignmentHistoryRepository;
    private final IncidentRepository incidentRepository;
    private final ResponseTeamRepository teamRepository;
    private final IncidentService incidentService;

    @Transactional
    public AssignmentResponse assign(CreateAssignmentRequest request, UUID dispatcherId) {
        Incident incident = incidentRepository.findById(request.incidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + request.incidentId()));

        // Only APPROVED incidents can move to DISPATCHED
        incidentService.validateTransition(incident.getStatus(), IncidentStatus.DISPATCHED);

        // PESSIMISTIC_WRITE lock (SELECT ... FOR UPDATE) prevents double-booking under concurrency
        ResponseTeam team = teamRepository.findByIdForUpdate(request.teamId())
                .orElseThrow(() -> new ResourceNotFoundException("Response team not found: " + request.teamId()));

        if (!team.isActive() || team.getAvailability() != TeamAvailability.AVAILABLE) {
            throw new ConflictException("Response team is not available for assignment: " + team.getName());
        }

        if (assignmentRepository.existsByTeamIdAndStatusIn(team.getId(), ACTIVE_STATUSES)) {
            throw new ConflictException("Response team already has an active assignment: " + team.getName());
        }

        Assignment assignment = Assignment.builder()
                .incident(incident)
                .team(team)
                .assignedBy(dispatcherId)
                .status(AssignmentStatus.ASSIGNED)
                .build();
        Assignment saved = assignmentRepository.save(assignment);

        // Update team + incident atomically inside the same transaction
        team.setAvailability(TeamAvailability.BUSY);
        teamRepository.save(team);

        IncidentStatus oldIncidentStatus = incident.getStatus();
        incident.setStatus(IncidentStatus.DISPATCHED);
        incidentRepository.save(incident);

        incidentService.recordHistory(
                incident, dispatcherId, "DISPATCHED",
                oldIncidentStatus, IncidentStatus.DISPATCHED,
                "Assigned team: " + team.getName()
        );
        recordHistory(saved, dispatcherId, null, AssignmentStatus.ASSIGNED, request.note());

        return AssignmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listMine(UUID responderUserId) {
        return assignmentRepository.findByTeamResponderUserIdOrderByAssignedAtDesc(responderUserId)
                .stream()
                .map(AssignmentResponse::from)
                .toList();
    }

    @Transactional
    public AssignmentResponse updateStatus(
            UUID assignmentId,
            UpdateAssignmentStatusRequest request,
            UUID callerId,
            String role
    ) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        enforceAccess(assignment, callerId, role);

        AssignmentStatus oldStatus = assignment.getStatus();
        AssignmentStatus target = request.targetStatus();
        validateTransition(oldStatus, target);

        Instant now = Instant.now();
        assignment.setStatus(target);

        ResponseTeam team = assignment.getTeam();
        Incident incident = assignment.getIncident();

        switch (target) {
            case ACCEPTED -> {
                assignment.setAcceptedAt(now);
                if (incident.getStatus() == IncidentStatus.DISPATCHED) {
                    incident.setStatus(IncidentStatus.IN_PROGRESS);
                    incidentRepository.save(incident);
                    incidentService.recordHistory(
                            incident, callerId, "IN_PROGRESS",
                            IncidentStatus.DISPATCHED, IncidentStatus.IN_PROGRESS,
                            "Team accepted assignment: " + team.getName()
                    );
                }
            }
            case ARRIVED -> assignment.setArrivedAt(now);
            case COMPLETED -> {
                assignment.setCompletedAt(now);
                team.setAvailability(TeamAvailability.AVAILABLE);
                teamRepository.save(team);
            }
            case REJECTED, CANCELLED -> {
                assignment.setCancellationReason(request.note());
                team.setAvailability(TeamAvailability.AVAILABLE);
                teamRepository.save(team);
            }
            default -> {
            }
        }

        Assignment saved = assignmentRepository.save(assignment);
        recordHistory(saved, callerId, oldStatus, target, request.note());
        return AssignmentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AssignmentHistoryResponse> getHistory(UUID assignmentId, UUID callerId, String role) {
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found: " + assignmentId));

        enforceAccess(assignment, callerId, role);

        return assignmentHistoryRepository.findByAssignmentIdOrderByCreatedAtAsc(assignmentId)
                .stream()
                .map(AssignmentHistoryResponse::from)
                .toList();
    }

    private void enforceAccess(Assignment assignment, UUID callerId, String role) {
        if ("ADMIN".equals(role) || "DISPATCHER".equals(role)) {
            return;
        }
        if ("RESPONDER".equals(role) && callerId.equals(assignment.getTeam().getResponderUserId())) {
            return;
        }
        throw new AccessDeniedException("Caller does not have access to this assignment");
    }

    private void validateTransition(AssignmentStatus current, AssignmentStatus target) {
        Set<AssignmentStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(AssignmentStatus.class));
        if (!allowed.contains(target)) {
            throw new InvalidStateTransitionException(
                    "Cannot transition assignment from " + current + " to " + target
            );
        }
    }

    private void recordHistory(
            Assignment assignment,
            UUID actorId,
            AssignmentStatus oldStatus,
            AssignmentStatus newStatus,
            String note
    ) {
        assignmentHistoryRepository.save(AssignmentHistory.builder()
                .assignment(assignment)
                .actorId(actorId)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .note(note)
                .build());
    }

    private static Map<AssignmentStatus, Set<AssignmentStatus>> buildAllowedTransitions() {
        Map<AssignmentStatus, Set<AssignmentStatus>> map = new EnumMap<>(AssignmentStatus.class);
        map.put(AssignmentStatus.ASSIGNED, EnumSet.of(
                AssignmentStatus.ACCEPTED, AssignmentStatus.REJECTED, AssignmentStatus.CANCELLED
        ));
        map.put(AssignmentStatus.ACCEPTED, EnumSet.of(AssignmentStatus.EN_ROUTE, AssignmentStatus.CANCELLED));
        map.put(AssignmentStatus.EN_ROUTE, EnumSet.of(AssignmentStatus.ARRIVED, AssignmentStatus.CANCELLED));
        map.put(AssignmentStatus.ARRIVED, EnumSet.of(AssignmentStatus.COMPLETED, AssignmentStatus.CANCELLED));
        map.put(AssignmentStatus.REJECTED, EnumSet.noneOf(AssignmentStatus.class));
        map.put(AssignmentStatus.COMPLETED, EnumSet.noneOf(AssignmentStatus.class));
        map.put(AssignmentStatus.CANCELLED, EnumSet.noneOf(AssignmentStatus.class));
        return map;
    }
}