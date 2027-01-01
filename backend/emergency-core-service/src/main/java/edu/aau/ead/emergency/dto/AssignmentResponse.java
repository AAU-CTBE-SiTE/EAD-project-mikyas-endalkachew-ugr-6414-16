package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.Assignment;
import edu.aau.ead.emergency.entity.AssignmentStatus;

import java.time.Instant;
import java.util.UUID;

public record AssignmentResponse(
        UUID id,
        UUID incidentId,
        String incidentTitle,
        UUID teamId,
        String teamName,
        UUID assignedBy,
        AssignmentStatus status,
        Instant assignedAt,
        Instant acceptedAt,
        Instant arrivedAt,
        Instant completedAt,
        String cancellationReason
) {
    public static AssignmentResponse from(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getIncident().getId(),
                assignment.getIncident().getTitle(),
                assignment.getTeam().getId(),
                assignment.getTeam().getName(),
                assignment.getAssignedBy(),
                assignment.getStatus(),
                assignment.getAssignedAt(),
                assignment.getAcceptedAt(),
                assignment.getArrivedAt(),
                assignment.getCompletedAt(),
                assignment.getCancellationReason()
        );
    }
}