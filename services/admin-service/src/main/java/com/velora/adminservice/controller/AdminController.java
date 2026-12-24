package com.velora.adminservice.controller;

import com.velora.adminservice.exception.ApiException;
import com.velora.adminservice.service.AdminAggregationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminAggregationService service;
    private final boolean enforceAdminHeader;

    public AdminController(
            AdminAggregationService service,
            @Value("${velora.admin.enforce-role-header:true}") boolean enforceAdminHeader) {
        this.service = service;
        this.enforceAdminHeader = enforceAdminHeader;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "admin-service");
    }

    @GetMapping("/summary")
    public Map<String, Object> summary(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.summary();
    }

    @GetMapping("/reports")
    public Map<String, Object> reports(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.reports();
    }

    @GetMapping("/incidents")
    public List<Map<String, Object>> incidents(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.listIncidents();
    }

    @PatchMapping("/incidents/{id}/status")
    public Map<String, Object> updateIncidentStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.updateIncidentStatus(id, body);
    }

    @PutMapping("/incidents/{id}/zone")
    public Map<String, Object> markIncidentZone(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Phone", required = false) String adminPhone) {
        requireAdmin(role);
        return service.markIncidentZone(id, body, adminPhone);
    }

    @GetMapping("/sos")
    public List<Map<String, Object>> sos(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.listSos();
    }

    @PatchMapping("/sos/{id}/status")
    public Map<String, Object> updateSosStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.updateSosStatus(id, body);
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.listUsers();
    }

    @PatchMapping("/users/{phone}/role")
    public Map<String, Object> updateUserRole(
            @PathVariable String phone,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.updateUserRole(phone, body);
    }

    @PatchMapping("/users/{phone}/status")
    public Map<String, Object> updateUserStatus(
            @PathVariable String phone,
            @RequestBody Map<String, Boolean> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.updateUserStatus(phone, body);
    }

    // ---- Police Account & Case Assignment Management ----

    @PostMapping("/police")
    public ResponseEntity<Map<String, Object>> createPolice(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPoliceAccount(body));
    }

    @GetMapping("/police")
    public List<Map<String, Object>> listPolice(@RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.listPoliceWithWorkload();
    }

    @PutMapping("/police/{id}/approve")
    public Map<String, Object> approvePolice(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {
        requireAdmin(role);
        return service.approvePoliceAccount(id, body);
    }

    @PutMapping("/police/{id}/assign-case")
    public Map<String, Object> assignCase(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Phone", required = false) String adminPhone) {
        requireAdmin(role);
        return service.assignCaseToOfficer(id, body, adminPhone);
    }

    private void requireAdmin(String role) {
        if (enforceAdminHeader && !"ADMIN".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ADMIN role required");
        }
    }
}
