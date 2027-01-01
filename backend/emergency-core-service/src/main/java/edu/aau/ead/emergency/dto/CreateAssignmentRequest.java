package edu.aau.ead.emergency.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateAssignmentRequest(
        @NotNull(message = "Incident ID is required")
        UUID incidentId,

        @NotNull(message = "Team ID is required")
        UUID teamId,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note
) {
}