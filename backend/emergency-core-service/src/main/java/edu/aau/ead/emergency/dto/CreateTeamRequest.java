package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.TeamType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateTeamRequest(
        @NotBlank(message = "Team name is required")
        @Size(max = 100, message = "Team name must be at most 100 characters")
        String name,

        @NotNull(message = "Team type is required")
        TeamType teamType,

        UUID responderUserId,

        @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
        @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
        BigDecimal latitude,

        @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
        @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
        BigDecimal longitude
) {
}