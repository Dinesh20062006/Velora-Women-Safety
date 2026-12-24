package com.velora.notificationservice.service;

import com.velora.notificationservice.dto.CreateNotificationRequest;
import com.velora.notificationservice.entity.Notification;
import com.velora.notificationservice.exception.ApiException;
import com.velora.notificationservice.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class NotificationService {

    private final NotificationRepository repo;
    private final String twilioSid;
    private final String twilioToken;
    private final String twilioFrom;
    private final RestClient twilioSmsClient;

    public NotificationService(
            NotificationRepository repo,
            @Value("${velora.twilio.account-sid:}") String twilioSid,
            @Value("${velora.twilio.auth-token:}") String twilioToken,
            @Value("${velora.twilio.from-number:}") String twilioFrom) {
        this.repo = repo;
        this.twilioSid = twilioSid != null ? twilioSid.trim() : "";
        this.twilioToken = twilioToken != null ? twilioToken.trim() : "";
        this.twilioFrom = twilioFrom != null ? twilioFrom.trim() : "";
        this.twilioSmsClient = RestClient.builder().baseUrl("https://api.twilio.com/2010-04-01").build();
    }

    public boolean isSmsConfigured() {
        return !twilioSid.isEmpty() && !twilioToken.isEmpty() && !twilioFrom.isEmpty();
    }

    public List<Notification> list(String phone) {
        if (phone != null && !phone.isBlank()) {
            return repo.findByRecipientPhoneOrderByCreatedAtDesc(phone.trim());
        }
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public long unreadCount(String phone) {
        return repo.countByRecipientPhoneAndReadFlagFalse(phone.trim());
    }

    public Notification create(CreateNotificationRequest req) {
        Notification n = new Notification();
        n.setRecipientPhone(req.getPhone() != null && !req.getPhone().isBlank() ? req.getPhone().trim() : "broadcast");
        n.setRecipientRole(req.getRecipientRole() != null ? req.getRecipientRole().trim().toUpperCase() : "USER");
        n.setRelatedIncidentId(req.getRelatedIncidentId() != null ? req.getRelatedIncidentId().trim() : "");
        n.setRelatedSosId(req.getRelatedSosId() != null ? req.getRelatedSosId().trim() : "");
        n.setTitle(req.getTitle() != null && !req.getTitle().isBlank() ? req.getTitle().trim() : "Velora Notification");
        n.setType(req.getType() != null ? req.getType().trim().toUpperCase() : "SAFETY_UPDATE");
        n.setChannel(req.getChannel() != null ? req.getChannel().trim().toUpperCase() : "IN_APP");
        n.setMessage(req.getMessage().trim());
        n.setDeliveryStatus("IN_APP".equals(n.getChannel()) ? "DELIVERED_IN_APP" : "DEV_MODE_LOGGED");
        return repo.save(n);
    }

    public Map<String, Object> sosDispatch(Map<String, Object> body) {
        String userPhone = String.valueOf(body.getOrDefault("phone", "")).trim();
        double lat = body.get("latitude") instanceof Number n ? n.doubleValue() : 0.0;
        double lng = body.get("longitude") instanceof Number n ? n.doubleValue() : 0.0;
        String notes = String.valueOf(body.getOrDefault("notes", "Emergency SOS")).trim();

        String alertText = String.format(Locale.US,
                "VELORA SOS ALERT from %s at (%.5f, %.5f). Note: %s",
                userPhone, lat, lng, notes);

        Notification self = new Notification();
        self.setRecipientPhone(userPhone);
        self.setRecipientRole("USER");
        self.setTitle("SOS Alert Logged");
        self.setType("SOS_ALERT");
        self.setChannel("IN_APP");
        self.setMessage("Your SOS alert was recorded at (" + lat + ", " + lng + ").");
        self.setDeliveryStatus("DELIVERED_IN_APP");
        repo.save(self);

        int count = 0;
        boolean anySmsSent = false;
        Object rawContacts = body.get("contacts");
        if (rawContacts instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> contact) {
                    Object rawPhone = contact.get("phone") != null ? contact.get("phone") : contact.get("contactPhone");
                    Object rawName = contact.get("name") != null ? contact.get("name") : contact.get("contactName");
                    String contactPhone = String.valueOf(rawPhone);
                    String contactName = String.valueOf(rawName);
                    String deliveryStatus = "DEV_MODE_LOGGED";
                    String channel = "SMS_DEV";

                    if (isSmsConfigured()) {
                        if (sendTwilioSms(contactPhone, alertText)) {
                            deliveryStatus = "SENT_SMS";
                            channel = "SMS_TWILIO";
                            anySmsSent = true;
                        } else {
                            deliveryStatus = "FAILED";
                            channel = "SMS_TWILIO";
                        }
                    }

                    Notification rec = new Notification();
                    rec.setRecipientPhone(contactPhone);
                    rec.setRecipientRole("USER");
                    rec.setTitle("SOS Emergency Alert");
                    rec.setType("SOS_ALERT");
                    rec.setChannel(channel);
                    rec.setMessage("To " + contactName + ": " + alertText);
                    rec.setDeliveryStatus(deliveryStatus);
                    repo.save(rec);
                    count++;
                }
            }
        }

        String mode = anySmsSent
                ? "TWILIO_SMS"
                : (count > 0 ? "DEV_MODE_LOGGED" : "NO_CONTACTS_RECORDED_ONLY");
        return Map.of(
                "dispatchedCount", count,
                "dispatchMode", mode,
                "smsConfigured", isSmsConfigured()
        );
    }

    public Notification markRead(String id) {
        Notification n = repo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        n.setReadFlag(true);
        return repo.save(n);
    }

    public Notification markPoliceRead(String id, String phone) {
        Notification n = repo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (phone != null && !phone.isBlank() && !phone.equals(n.getRecipientPhone())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cannot mark another officer's notification");
        }
        n.setReadFlag(true);
        return repo.save(n);
    }

    @Transactional
    public Map<String, Object> markAllRead(String phone) {
        List<Notification> items = repo.findByRecipientPhoneOrderByCreatedAtDesc(phone.trim());
        for (Notification n : items) {
            n.setReadFlag(true);
        }
        repo.saveAll(items);
        return Map.of("updated", items.size());
    }

    private boolean sendTwilioSms(String toPhone, String text) {
        try {
            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("To", toPhone);
            form.add("From", twilioFrom);
            form.add("Body", text);
            String raw = twilioSid + ":" + twilioToken;
            String auth = "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
            twilioSmsClient.post()
                    .uri("/Accounts/{sid}/Messages.json", twilioSid)
                    .header(HttpHeaders.AUTHORIZATION, auth)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
