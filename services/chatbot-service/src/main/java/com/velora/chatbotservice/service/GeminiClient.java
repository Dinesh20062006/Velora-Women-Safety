package com.velora.chatbotservice.service;

import com.velora.chatbotservice.entity.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class GeminiClient {

    private static final String SYSTEM_PROMPT =
            "You are Velora AI Safety Assistant for the Velora Women's Safety Ecosystem. "
                    + "Provide calm, practical guidance on personal safety preparedness and how to use Velora features "
                    + "(Emergency SOS, Safe Route Finder, Incident Reporting, Emergency Contacts, Red/Yellow/Green Safety Zones). "
                    + "Always remind users in immediate danger to call local emergency services (112 or 911) directly. Keep responses clear and concise.";

    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public GeminiClient(
            @Value("${velora.gemini.api-key:}") String apiKey,
            @Value("${velora.gemini.model:gemini-3.5-flash-lite}") String model) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model != null && !model.isBlank() ? model.trim() : "gemini-3.5-flash-lite";
        SimpleClientHttpRequestFactory rf = new SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(5000);
        rf.setReadTimeout(15000);
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(rf)
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String askGemini(String message) {
        return askGemini(List.of(), message);
    }

    @SuppressWarnings("unchecked")
    public String askGemini(List<ChatMessage> recentHistory, String message) {
        List<Map<String, Object>> contents = new ArrayList<>();
        if (recentHistory != null) {
            int start = Math.max(0, recentHistory.size() - 6);
            for (int i = start; i < recentHistory.size(); i++) {
                ChatMessage m = recentHistory.get(i);
                String role = "USER".equalsIgnoreCase(m.getSender()) ? "user" : "model";
                contents.add(Map.of("role", role, "parts", List.of(Map.of("text", m.getContent()))));
            }
        }
        contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", message))));

        Map<String, Object> payload = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", SYSTEM_PROMPT))),
                "contents", contents
        );

        Exception lastErr = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                Map<String, Object> response = restClient.post()
                        .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .body(Map.class);

                if (response != null && response.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                    if (candidates.get(0) instanceof Map<?, ?> c0
                            && c0.get("content") instanceof Map<?, ?> content
                            && content.get("parts") instanceof List<?> parts && !parts.isEmpty()
                            && parts.get(0) instanceof Map<?, ?> p0 && p0.get("text") != null) {
                        return String.valueOf(p0.get("text")).trim();
                    }
                }
                throw new IllegalStateException("Unexpected Gemini API response structure");
            } catch (Exception ex) {
                lastErr = ex;
                if (attempt == 0) {
                    try { Thread.sleep(600); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
                }
            }
        }
        throw new IllegalStateException("Gemini request failed: " + (lastErr != null ? lastErr.getMessage() : "unknown"));
    }
}
