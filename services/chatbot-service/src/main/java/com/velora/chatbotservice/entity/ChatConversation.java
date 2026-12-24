package com.velora.chatbotservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "chat_conversations", indexes = @Index(name = "idx_conv_phone", columnList = "userPhone"))
public class ChatConversation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 32)
    private String userPhone;

    @Column(nullable = false, length = 200)
    private String title = "Safety Assistant Session";

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public String getUserPhone() { return userPhone; }
    public void setUserPhone(String userPhone) { this.userPhone = userPhone; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
