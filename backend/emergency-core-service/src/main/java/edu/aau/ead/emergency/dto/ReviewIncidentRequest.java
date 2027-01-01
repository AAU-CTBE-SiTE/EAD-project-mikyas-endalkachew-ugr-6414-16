package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.IncidentPriority;
import edu.aau.ead.emergency.entity.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewIncidentRequest(
        @NotNull(message = "Target status is required")
        IncidentStatus targetStatus,

        IncidentPriority priority,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note
) {
}