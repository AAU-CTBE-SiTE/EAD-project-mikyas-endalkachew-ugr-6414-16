package edu.aau.ead.emergency.controller;

import edu.aau.ead.emergency.dto.CreateIncidentRequest;
import edu.aau.ead.emergency.dto.IncidentHistoryResponse;
import edu.aau.ead.emergency.dto.IncidentResponse;
import edu.aau.ead.emergency.dto.ReviewIncidentRequest;
import edu.aau.ead.emergency.entity.IncidentCategory;
import edu.aau.ead.emergency.entity.IncidentPriority;
import edu.aau.ead.emergency.entity.IncidentStatus;
import edu.aau.ead.emergency.service.IncidentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @PostMapping
    public ResponseEntity<IncidentResponse> create(
            @Valid @RequestBody CreateIncidentRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID reporterId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(incidentService.create(request, reporterId));
    }

    @GetMapping("/mine")
    public Page<IncidentResponse> listMine(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return incidentService.listMine(UUID.fromString(jwt.getSubject()), pageable);
    }

    @GetMapping
    public Page<IncidentResponse> listAll(
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) IncidentPriority priority,
            @RequestParam(required = false) IncidentCategory category,
            @RequestParam(required = false) String q,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return incidentService.listAll(status, priority, category, q, pageable);
    }

    @GetMapping("/{id}")
    public IncidentResponse getById(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return incidentService.getById(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }

    @PatchMapping("/{id}/review")
    public IncidentResponse review(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewIncidentRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return incidentService.review(id, request, UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/{id}/resolve")
    public IncidentResponse resolve(
            @PathVariable UUID id,
            @RequestParam(required = false) String note,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return incidentService.resolve(id, UUID.fromString(jwt.getSubject()), note);
    }

    @GetMapping("/{id}/history")
    public List<IncidentHistoryResponse> getHistory(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return incidentService.getHistory(id, UUID.fromString(jwt.getSubject()), jwt.getClaimAsString("role"));
    }
}