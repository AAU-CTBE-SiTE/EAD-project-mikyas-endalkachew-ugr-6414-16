package edu.aau.ead.ai.dto;

import java.util.List;

public record AiChatResponse(
        String question,
        String answer,
        String model,
        long totalTimeMs,
        List<ToolCallRecord> toolCalls
) {
}