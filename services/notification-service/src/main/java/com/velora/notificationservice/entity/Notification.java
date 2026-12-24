package com.velora.notificationservice.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notif_phone", columnList = "recipientPhone,readFlag"))
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, length = 32)
    private String recipientPhone;

    @Column(length = 16)
    private String recipientRole = "USER";

    @Column(length = 64)
    private String relatedIncidentId = "";

    @Column(length = 64)
    private String relatedSosId = "";

    @Column(nullable = false, length = 160)
    private String title = "Velora Notification";

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false, length = 48)
    private String type = "SAFETY_UPDATE";

    @Column(nullable = false, length = 32)
    private String channel = "IN_APP";

    @Column(nullable = false, length = 48)
    private String deliveryStatus = "DELIVERED_IN_APP";

    @Column(nullable = false)
    private boolean readFlag = false;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }
    public String getRelatedIncidentId() { return relatedIncidentId; }
    public void setRelatedIncidentId(String relatedIncidentId) { this.relatedIncidentId = relatedIncidentId; }
    public String getRelatedSosId() { return relatedSosId; }
    public void setRelatedSosId(String relatedSosId) { this.relatedSosId = relatedSosId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
    public boolean isReadFlag() { return readFlag; }
    public void setReadFlag(boolean readFlag) { this.readFlag = readFlag; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
