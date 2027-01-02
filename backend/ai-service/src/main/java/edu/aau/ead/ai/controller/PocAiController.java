package edu.aau.ead.ai.controller;

import edu.aau.ead.ai.tool.PocEmergencyTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class PocAiController {

    private final ChatClient chatClient;
    private final PocEmergencyTools pocTools;

    public PocAiController(ChatClient.Builder builder, PocEmergencyTools pocTools) {
        this.chatClient = builder.build();
        this.pocTools = pocTools;
    }

    @PostMapping("/poc")
    public Map<String, String> ask(@RequestBody Map<String, String> body) {
        String question = body.getOrDefault("question", "How many MEDICAL units are available right now?");
        String answer = chatClient.prompt()
                .system("You are an emergency operations assistant. Always use the provided tools to answer questions about team readiness.")
                .user(question)
                .tools(pocTools)
                .call()
                .content();
        return Map.of("question", question, "answer", answer != null ? answer : "");
    }
}