package edu.aau.ead.emergency.service;

import edu.aau.ead.emergency.dto.CreateTeamRequest;
import edu.aau.ead.emergency.dto.ResponseTeamResponse;
import edu.aau.ead.emergency.entity.ResponseTeam;
import edu.aau.ead.emergency.entity.TeamAvailability;
import edu.aau.ead.emergency.entity.TeamType;
import edu.aau.ead.emergency.exception.ConflictException;
import edu.aau.ead.emergency.repository.ResponseTeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResponseTeamService {

    private final ResponseTeamRepository teamRepository;

    @Transactional
    public ResponseTeamResponse create(CreateTeamRequest request) {
        String name = request.name().trim();
        if (teamRepository.existsByName(name)) {
            throw new ConflictException("Response team already exists with name: " + name);
        }

        ResponseTeam team = ResponseTeam.builder()
                .name(name)
                .teamType(request.teamType())
                .availability(TeamAvailability.AVAILABLE)
                .responderUserId(request.responderUserId())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .active(true)
                .build();

        return ResponseTeamResponse.from(teamRepository.save(team));
    }

    @Transactional(readOnly = true)
    public List<ResponseTeamResponse> listAll() {
        return teamRepository.findAll().stream()
                .map(ResponseTeamResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ResponseTeamResponse> listAvailable(TeamType teamType) {
        List<ResponseTeam> teams = (teamType != null)
                ? teamRepository.findByActiveTrueAndAvailabilityAndTeamType(TeamAvailability.AVAILABLE, teamType)
                : teamRepository.findByActiveTrueAndAvailability(TeamAvailability.AVAILABLE);

        return teams.stream().map(ResponseTeamResponse::from).toList();
    }
}