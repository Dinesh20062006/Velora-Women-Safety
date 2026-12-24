package com.velora.chatbotservice.controller;

import com.velora.chatbotservice.dto.ChatRequest;
import com.velora.chatbotservice.entity.ChatConversation;
import com.velora.chatbotservice.entity.ChatMessage;
import com.velora.chatbotservice.service.ChatbotService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatbotController {

    private final ChatbotService service;

    public ChatbotController(ChatbotService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "chatbot-service",
                "geminiConfigured", service.isGeminiConfigured(),
                "mode", service.isGeminiConfigured() ? "GEMINI" : "DEV_FALLBACK"
        );
    }

    @GetMapping("/conversations/{phone}")
    public List<ChatConversation> conversations(@PathVariable String phone) {
        return service.listConversations(phone);
    }

    @GetMapping("/history/{phone}")
    public List<ChatMessage> history(@PathVariable String phone) {
        return service.historyForUser(phone);
    }

    @PostMapping
    public Map<String, Object> chat(
            @Valid @RequestBody ChatRequest req,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        return service.chat(req, authPhone);
    }
}
