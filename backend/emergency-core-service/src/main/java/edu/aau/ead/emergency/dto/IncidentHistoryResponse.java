package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.IncidentHistory;
import edu.aau.ead.emergency.entity.IncidentStatus;

import java.time.Instant;
import java.util.UUID;

public record IncidentHistoryResponse(
        UUID id,
        UUID incidentId,
        UUID actorId,
        String action,
        IncidentStatus oldStatus,
        IncidentStatus newStatus,
        String note,
        Instant createdAt
) {
    public static IncidentHistoryResponse from(IncidentHistory history) {
        return new IncidentHistoryResponse(
                history.getId(),
                history.getIncident().getId(),
                history.getActorId(),
                history.getAction(),
                history.getOldStatus(),
                history.getNewStatus(),
                history.getNote(),
                history.getCreatedAt()
        );
    }
}