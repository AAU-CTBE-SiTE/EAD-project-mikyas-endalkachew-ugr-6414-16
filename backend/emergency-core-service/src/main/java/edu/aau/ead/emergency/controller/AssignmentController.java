package edu.aau.ead.emergency.controller;

import edu.aau.ead.emergency.dto.AssignmentHistoryResponse;
import edu.aau.ead.emergency.dto.AssignmentResponse;
import edu.aau.ead.emergency.dto.CreateAssignmentRequest;
import edu.aau.ead.emergency.dto.UpdateAssignmentStatusRequest;
import edu.aau.ead.emergency.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;

    @PostMapping
    public ResponseEntity<AssignmentResponse> assign(
            @Valid @RequestBody CreateAssignmentRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.assign(request, UUID.fromString(jwt.getSubject())));
    }

    @GetMapping("/mine")
    public List<AssignmentResponse> listMine(@AuthenticationPrincipal Jwt jwt) {
        return assignmentService.listMine(UUID.fromString(jwt.getSubject()));
    }

    @PatchMapping("/{id}/status")
    public AssignmentResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAssignmentStatusRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return assignmentService.updateStatus(
                id, request, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role")
        );
    }

    @GetMapping("/{id}/history")
    public List<AssignmentHistoryResponse> getHistory(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return assignmentService.getHistory(
                id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role")
        );
    }
}