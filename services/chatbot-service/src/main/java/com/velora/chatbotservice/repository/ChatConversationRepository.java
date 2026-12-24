package com.velora.chatbotservice.repository;

import com.velora.chatbotservice.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, String> {
    List<ChatConversation> findByUserPhoneOrderByUpdatedAtDesc(String userPhone);
    Optional<ChatConversation> findTopByUserPhoneOrderByUpdatedAtDesc(String userPhone);
}
