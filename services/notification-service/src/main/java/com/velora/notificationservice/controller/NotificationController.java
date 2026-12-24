package com.velora.notificationservice.controller;

import com.velora.notificationservice.dto.CreateNotificationRequest;
import com.velora.notificationservice.entity.Notification;
import com.velora.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "notification-service",
                "smsConfigured", service.isSmsConfigured()
        );
    }

    @GetMapping
    public List<Notification> list(@RequestParam(required = false) String phone) {
        return service.list(phone);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@RequestParam String phone) {
        return Map.of("unread", service.unreadCount(phone));
    }

    @PostMapping
    public Notification create(@Valid @RequestBody CreateNotificationRequest req) {
        return service.create(req);
    }

    @PostMapping("/sos-dispatch")
    public Map<String, Object> sosDispatch(@RequestBody Map<String, Object> body) {
        return service.sosDispatch(body);
    }

    @PatchMapping("/{id}/read")
    public Notification markRead(@PathVariable String id) {
        return service.markRead(id);
    }

    @PatchMapping("/read-all")
    public Map<String, Object> markAllRead(@RequestParam String phone) {
        return service.markAllRead(phone);
    }
}
