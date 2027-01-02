package edu.aau.ead.ai.service;

import edu.aau.ead.ai.dto.AiChatResponse;
import edu.aau.ead.ai.dto.ToolCallRecord;
import edu.aau.ead.ai.tool.EmergencyReadTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class AiAssistantService {

    private static final String SYSTEM_PROMPT = """
        You are the Emergency Operations Assistant for an educational simulated dispatch system.
        Rules:
        1. ALWAYS use the provided tools to retrieve real incident, statistics, and response-team data.
        2. NEVER invent numbers, IDs, titles, statuses, or team names.
        3. If a tool returns an error or empty result, state that clearly.
        4. You are strictly READ-ONLY: you cannot assign teams, approve incidents, or change any state.
        5. Format your answer concisely in plain language, using bullet points or a short markdown table when listing multiple items.
        """;

    private final ChatClient chatClient;
    private final RestClient emergencyCoreClient;
    private final String modelName;

    public AiAssistantService(
            ChatClient.Builder builder,
            @Qualifier("emergencyCoreClient") RestClient emergencyCoreClient,
            @Value("${spring.ai.ollama.chat.options.model:unknown}") String modelName
    ) {
        this.chatClient = builder.build();
        this.emergencyCoreClient = emergencyCoreClient;
        this.modelName = modelName;
    }

    public AiChatResponse ask(String question, String bearerToken) {
        long start = System.currentTimeMillis();
        List<ToolCallRecord> toolCalls = Collections.synchronizedList(new ArrayList<>());
        EmergencyReadTools tools = new EmergencyReadTools(emergencyCoreClient, bearerToken, toolCalls);

        String answer = chatClient.prompt()
                .system(SYSTEM_PROMPT)
                .user(question)
                .tools(tools)
                .call()
                .content();

        long totalMs = System.currentTimeMillis() - start;
        return new AiChatResponse(
                question,
                answer != null ? answer : "No response generated.",
                modelName,
                totalMs,
                List.copyOf(toolCalls)
        );
    }
}