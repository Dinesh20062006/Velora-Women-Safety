package com.velora.notificationservice.controller;

import com.velora.notificationservice.entity.Notification;
import com.velora.notificationservice.exception.ApiException;
import com.velora.notificationservice.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/police/notifications")
public class PoliceNotificationController {

    private final NotificationService service;

    public PoliceNotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<Notification> list(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Phone", required = false) String phone) {
        requirePolice(role);
        return service.list(phone);
    }

    @PutMapping("/{id}/read")
    public Notification markRead(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Phone", required = false) String phone) {
        requirePolice(role);
        return service.markPoliceRead(id, phone);
    }

    private void requirePolice(String role) {
        if (!"POLICE".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POLICE role required");
        }
    }
}
