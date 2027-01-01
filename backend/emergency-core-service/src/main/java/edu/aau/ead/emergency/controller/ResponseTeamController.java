package edu.aau.ead.emergency.controller;

import edu.aau.ead.emergency.dto.CreateTeamRequest;
import edu.aau.ead.emergency.dto.ResponseTeamResponse;
import edu.aau.ead.emergency.entity.TeamType;
import edu.aau.ead.emergency.service.ResponseTeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class ResponseTeamController {

    private final ResponseTeamService teamService;

    @PostMapping
    public ResponseEntity<ResponseTeamResponse> create(@Valid @RequestBody CreateTeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teamService.create(request));
    }

    @GetMapping
    public List<ResponseTeamResponse> listAll() {
        return teamService.listAll();
    }

    @GetMapping("/available")
    public List<ResponseTeamResponse> listAvailable(@RequestParam(required = false) TeamType teamType) {
        return teamService.listAvailable(teamType);
    }
}