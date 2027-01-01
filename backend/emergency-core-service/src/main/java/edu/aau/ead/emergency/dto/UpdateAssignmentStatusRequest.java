package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.AssignmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateAssignmentStatusRequest(
        @NotNull(message = "Target status is required")
        AssignmentStatus targetStatus,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note
) {
}