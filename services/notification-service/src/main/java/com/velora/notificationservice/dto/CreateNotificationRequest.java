package com.velora.notificationservice.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateNotificationRequest {
    private String phone = "broadcast";
    private String recipientRole = "USER";
    private String relatedIncidentId = "";
    private String relatedSosId = "";
    private String title = "Velora Notification";
    private String type = "SAFETY_UPDATE";
    private String channel = "IN_APP";

    @NotBlank(message = "Message is required")
    private String message;

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }
    public String getRelatedIncidentId() { return relatedIncidentId; }
    public void setRelatedIncidentId(String relatedIncidentId) { this.relatedIncidentId = relatedIncidentId; }
    public String getRelatedSosId() { return relatedSosId; }
    public void setRelatedSosId(String relatedSosId) { this.relatedSosId = relatedSosId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
