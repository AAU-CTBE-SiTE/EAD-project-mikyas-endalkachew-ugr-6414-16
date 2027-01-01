package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.Incident;
import edu.aau.ead.emergency.entity.IncidentCategory;
import edu.aau.ead.emergency.entity.IncidentPriority;
import edu.aau.ead.emergency.entity.IncidentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record IncidentResponse(
        UUID id,
        UUID reporterId,
        IncidentCategory category,
        String title,
        String description,
        BigDecimal latitude,
        BigDecimal longitude,
        String locationDescription,
        IncidentPriority priority,
        IncidentStatus status,
        UUID reviewedBy,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt
) {
    public static IncidentResponse from(Incident incident) {
        return new IncidentResponse(
                incident.getId(),
                incident.getReporterId(),
                incident.getCategory(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getLatitude(),
                incident.getLongitude(),
                incident.getLocationDescription(),
                incident.getPriority(),
                incident.getStatus(),
                incident.getReviewedBy(),
                incident.getCreatedAt(),
                incident.getUpdatedAt(),
                incident.getResolvedAt()
        );
    }
}