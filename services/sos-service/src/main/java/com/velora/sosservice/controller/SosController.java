package com.velora.sosservice.controller;

import com.velora.sosservice.dto.TriggerSosRequest;
import com.velora.sosservice.entity.SOSRequest;
import com.velora.sosservice.service.SosService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sos")
public class SosController {

    private final SosService service;

    public SosController(SosService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "sos-service");
    }

    @GetMapping
    public List<SOSRequest> all() {
        return service.listAll();
    }

    @GetMapping("/user/{phone}")
    public List<SOSRequest> byUser(@PathVariable String phone) {
        return service.listByUser(phone);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> trigger(
            @Valid @RequestBody TriggerSosRequest req,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.triggerSos(req, authPhone));
    }

    @PatchMapping("/{id}/cancel")
    public SOSRequest cancel(@PathVariable String id) {
        return service.updateStatus(id, "CANCELLED");
    }

    @PatchMapping("/{id}/resolve")
    public SOSRequest resolve(@PathVariable String id) {
        return service.updateStatus(id, "RESOLVED");
    }

    @PatchMapping("/{id}/status")
    public SOSRequest updateStatus(@PathVariable String id, @RequestBody Map<String, String> body) {
        return service.updateStatus(id, body.getOrDefault("status", ""));
    }

    @PutMapping("/{id}/assign")
    public SOSRequest assign(@PathVariable String id, @RequestBody Map<String, String> body) {
        return service.assignToOfficer(
                id,
                body.getOrDefault("policeOfficerId", ""),
                body.getOrDefault("officialPoliceId", ""),
                body.getOrDefault("officerName", ""),
                body.getOrDefault("officerPhone", "")
        );
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return service.stats();
    }
}
