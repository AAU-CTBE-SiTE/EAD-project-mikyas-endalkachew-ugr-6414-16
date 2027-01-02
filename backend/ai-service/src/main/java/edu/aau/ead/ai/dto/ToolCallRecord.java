package edu.aau.ead.ai.dto;

public record ToolCallRecord(
        String toolName,
        String arguments,
        String service,
        int status,
        long durationMs
) {
}