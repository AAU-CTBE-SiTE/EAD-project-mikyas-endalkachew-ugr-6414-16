package edu.aau.ead.ai.tool;

import edu.aau.ead.ai.dto.ToolCallRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.function.Supplier;

@Slf4j
public class EmergencyReadTools {

    private final RestClient emergencyClient;
    private final String bearerToken;
    private final List<ToolCallRecord> trace;

    public EmergencyReadTools(RestClient emergencyClient, String bearerToken, List<ToolCallRecord> trace) {
        this.emergencyClient = emergencyClient;
        this.bearerToken = bearerToken;
        this.trace = trace;
    }

    @Tool(description = "Search emergency incidents with optional filters: status (SUBMITTED, UNDER_REVIEW, APPROVED, DISPATCHED, IN_PROGRESS, RESOLVED, REJECTED, CANCELLED), priority (LOW, MEDIUM, HIGH, CRITICAL), category (MEDICAL, FIRE, POLICE, RESCUE). Returns a page of real incidents.")
    public String findIncidents(
            @ToolParam(required = false, description = "Incident status filter") String status,
            @ToolParam(required = false, description = "Incident priority filter") String priority,
            @ToolParam(required = false, description = "Incident category filter") String category
    ) {
        String args = "status=" + status + ", priority=" + priority + ", category=" + category;
        return executeGet("findIncidents", args, uriBuilder -> {
            var builder = uriBuilder.path("/api/incidents").queryParam("size", 20);
            if (isPresent(status)) builder.queryParam("status", status.trim().toUpperCase());
            if (isPresent(priority)) builder.queryParam("priority", priority.trim().toUpperCase());
            if (isPresent(category)) builder.queryParam("category", category.trim().toUpperCase());
            return builder.build();
        });
    }

    @Tool(description = "Get full details for a single emergency incident by its UUID")
    public String getIncidentDetails(
            @ToolParam(description = "The UUID of the incident") String incidentId
    ) {
        return executeGet("getIncidentDetails", "incidentId=" + incidentId,
                uriBuilder -> uriBuilder.path("/api/incidents/{id}").build(incidentId.trim()));
    }

    @Tool(description = "List currently available active response teams, optionally filtered by teamType (MEDICAL, FIRE, POLICE, RESCUE)")
    public String getAvailableTeams(
            @ToolParam(required = false, description = "Team type filter: MEDICAL, FIRE, POLICE, or RESCUE") String teamType
    ) {
        return executeGet("getAvailableTeams", "teamType=" + teamType, uriBuilder -> {
            var builder = uriBuilder.path("/api/teams/available");
            if (isPresent(teamType)) builder.queryParam("teamType", teamType.trim().toUpperCase());
            return builder.build();
        });
    }

    @Tool(description = "Get summary statistics of all emergency incidents grouped by status, plus total incident count and available team count")
    public String getIncidentStatistics() {
        return executeGet("getIncidentStatistics", "none",
                uriBuilder -> uriBuilder.path("/api/incidents/stats").build());
    }

    private String executeGet(
            String toolName,
            String args,
            java.util.function.Function<org.springframework.web.util.UriBuilder, java.net.URI> uriFn
    ) {
        long start = System.currentTimeMillis();
        try {
            String body = emergencyClient.get()
                    .uri(uriFn)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .body(String.class);

            long duration = System.currentTimeMillis() - start;
            trace.add(new ToolCallRecord(toolName, args, "emergency-core-service", 200, duration));
            log.info("Tool {}({}) -> 200 in {} ms", toolName, args, duration);
            return body != null ? body : "{}";
        } catch (RestClientResponseException ex) {
            long duration = System.currentTimeMillis() - start;
            trace.add(new ToolCallRecord(toolName, args, "emergency-core-service", ex.getStatusCode().value(), duration));
            log.warn("Tool {}({}) -> {} in {} ms", toolName, args, ex.getStatusCode().value(), duration);
            return "{\"error\":\"HTTP " + ex.getStatusCode().value() + " from emergency-core-service\"}";
        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - start;
            trace.add(new ToolCallRecord(toolName, args, "emergency-core-service", 503, duration));
            log.error("Tool {}({}) failed in {} ms: {}", toolName, args, duration, ex.getMessage());
            return "{\"error\":\"emergency-core-service is currently unavailable\"}";
        }
    }

    private boolean isPresent(String value) {
        return value != null && !value.isBlank() && !"null".equalsIgnoreCase(value.trim());
    }
}