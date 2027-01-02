package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.IncidentStatus;

import java.util.Map;

public record IncidentStatsResponse(
        long totalIncidents,
        Map<IncidentStatus, Long> countsByStatus,
        long availableTeams
) {
}