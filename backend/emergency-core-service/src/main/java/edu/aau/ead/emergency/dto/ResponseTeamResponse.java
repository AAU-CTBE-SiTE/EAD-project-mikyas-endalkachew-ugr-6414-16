package edu.aau.ead.emergency.dto;

import edu.aau.ead.emergency.entity.ResponseTeam;
import edu.aau.ead.emergency.entity.TeamAvailability;
import edu.aau.ead.emergency.entity.TeamType;

import java.math.BigDecimal;
import java.util.UUID;

public record ResponseTeamResponse(
        UUID id,
        String name,
        TeamType teamType,
        TeamAvailability availability,
        UUID responderUserId,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean active
) {
    public static ResponseTeamResponse from(ResponseTeam team) {
        return new ResponseTeamResponse(
                team.getId(),
                team.getName(),
                team.getTeamType(),
                team.getAvailability(),
                team.getResponderUserId(),
                team.getLatitude(),
                team.getLongitude(),
                team.isActive()
        );
    }
}