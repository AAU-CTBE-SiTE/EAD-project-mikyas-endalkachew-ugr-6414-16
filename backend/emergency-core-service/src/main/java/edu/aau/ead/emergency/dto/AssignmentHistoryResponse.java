package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.AssignmentHistory;
import edu.aau.ead.emergency.entity.AssignmentStatus;

import java.time.Instant;
import java.util.UUID;

public record AssignmentHistoryResponse(
        UUID id,
        UUID assignmentId,
        UUID actorId,
        AssignmentStatus oldStatus,
        AssignmentStatus newStatus,
        String note,
        Instant createdAt
) {
    public static AssignmentHistoryResponse from(AssignmentHistory history) {
        return new AssignmentHistoryResponse(
                history.getId(),
                history.getAssignment().getId(),
                history.getActorId(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getNote(),
                history.getCreatedAt()
        );
    }
}