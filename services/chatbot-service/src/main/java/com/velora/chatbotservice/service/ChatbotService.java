package com.velora.chatbotservice.service;

import com.velora.chatbotservice.dto.ChatRequest;
import com.velora.chatbotservice.entity.ChatConversation;
import com.velora.chatbotservice.entity.ChatMessage;
import com.velora.chatbotservice.repository.ChatConversationRepository;
import com.velora.chatbotservice.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ChatbotService {

    private final ChatConversationRepository convRepo;
    private final ChatMessageRepository msgRepo;
    private final GeminiClient geminiClient;

    public ChatbotService(
            ChatConversationRepository convRepo,
            ChatMessageRepository msgRepo,
            GeminiClient geminiClient) {
        this.convRepo = convRepo;
        this.msgRepo = msgRepo;
        this.geminiClient = geminiClient;
    }

    public boolean isGeminiConfigured() {
        return geminiClient.isConfigured();
    }

    public List<ChatConversation> listConversations(String phone) {
        return convRepo.findByUserPhoneOrderByUpdatedAtDesc(phone.trim());
    }

    public List<ChatMessage> historyForUser(String phone) {
        return convRepo.findTopByUserPhoneOrderByUpdatedAtDesc(phone.trim())
                .map(c -> msgRepo.findByConversationIdOrderByCreatedAtAsc(c.getId()))
                .orElse(List.of());
    }

    public Map<String, Object> chat(ChatRequest req, String authPhone) {
        String phone = req.getPhone() != null && !req.getPhone().isBlank() && !"anonymous".equals(req.getPhone())
                ? req.getPhone().trim()
                : (authPhone != null && !authPhone.isBlank() ? authPhone.trim() : "anonymous");

        ChatConversation conv = resolveConversation(req.getConversationId(), phone, req.getMessage());
        List<ChatMessage> prior = msgRepo.findByConversationIdOrderByCreatedAtAsc(conv.getId());

        ChatMessage userMsg = new ChatMessage();
        userMsg.setConversation(conv);
        userMsg.setSender("USER");
        userMsg.setContent(req.getMessage().trim());
        userMsg.setProvider("USER");
        msgRepo.save(userMsg);

        String reply;
        String provider;
        if (geminiClient.isConfigured()) {
            try {
                reply = geminiClient.askGemini(prior, req.getMessage().trim());
                provider = "GEMINI";
            } catch (Exception ex) {
                reply = fallbackReply(req.getMessage());
                provider = "DEV_FALLBACK";
            }
        } else {
            reply = fallbackReply(req.getMessage());
            provider = "DEV_FALLBACK";
        }

        ChatMessage botMsg = new ChatMessage();
        botMsg.setConversation(conv);
        botMsg.setSender("ASSISTANT");
        botMsg.setContent(reply);
        botMsg.setProvider(provider);
        ChatMessage savedBot = msgRepo.save(botMsg);

        conv.setUpdatedAt(Instant.now());
        convRepo.save(conv);

        return Map.of(
                "conversationId", conv.getId(),
                "messageId", savedBot.getId(),
                "reply", reply,
                "provider", provider,
                "geminiConfigured", geminiClient.isConfigured(),
                "createdAt", savedBot.getCreatedAt()
        );
    }

    private ChatConversation resolveConversation(String convId, String phone, String firstMessage) {
        if (convId != null && !convId.isBlank()) {
            var existing = convRepo.findById(convId);
            if (existing.isPresent()) return existing.get();
        }
        return convRepo.findTopByUserPhoneOrderByUpdatedAtDesc(phone).orElseGet(() -> {
            ChatConversation c = new ChatConversation();
            c.setUserPhone(phone);
            String title = firstMessage.length() > 50 ? firstMessage.substring(0, 50) + "..." : firstMessage;
            c.setTitle(title);
            return convRepo.save(c);
        });
    }

    private String fallbackReply(String raw) {
        String q = raw.toLowerCase(Locale.ROOT);
        if (q.contains("sos") || q.contains("emergency") || q.contains("danger")) {
            return "In immediate danger, dial local emergency services (112 or 911) right away. "
                    + "In Velora, click Emergency SOS to start the 5-second countdown, capture GPS, and notify your emergency contacts.";
        }
        if (q.contains("incident") || q.contains("complaint") || q.contains("report") || q.contains("street")) {
            return "Go to Report Incident, select a category, enter location and description, attach optional photos, and submit to receive a tracking ID (VEL-INC-XXXXXX).";
        }
        if (q.contains("route") || q.contains("risk") || q.contains("safe") || q.contains("commut")) {
            return "Open Safe Route Finder to compare candidate routes using Google Maps and illustrative ML risk scoring. Always stay in well-lit, populated areas and share your trip with trusted contacts.";
        }
        if (q.contains("contact") || q.contains("trusted")) {
            return "Open Emergency Contacts from the sidebar to add or manage trusted family and friends who will be alerted during an SOS.";
        }
        return "Velora Assistant (Development Fallback Mode — configure GEMINI_API_KEY for live Gemini AI): "
                + "Ask me about Emergency SOS, Report Incident, Safe Route Finder, or Emergency Contacts.";
    }
}
