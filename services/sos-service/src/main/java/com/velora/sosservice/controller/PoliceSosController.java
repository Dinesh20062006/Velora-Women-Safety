package com.velora.sosservice.controller;

import com.velora.sosservice.entity.SOSRequest;
import com.velora.sosservice.entity.SOSResponse;
import com.velora.sosservice.exception.ApiException;
import com.velora.sosservice.service.SosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/police/sos")
public class PoliceSosController {

    private final SosService service;

    public PoliceSosController(SosService service) {
        this.service = service;
    }

    @GetMapping
    public List<SOSRequest> listAuthorized(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId) {
        requirePolice(role);
        return service.listAuthorizedForOfficer(officerId);
    }

    @GetMapping("/nearby")
    public List<Map<String, Object>> listNearby(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm) {
        requirePolice(role);
        return service.listNearbyActiveSos(lat, lng, radiusKm);
    }

    @PutMapping("/{id}/claim")
    public SOSRequest claimNearby(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode,
            @RequestBody(required = false) Map<String, String> body) {
        requirePolice(role);
        String notes = body != null ? body.getOrDefault("responseNotes", "") : "";
        return service.policeClaimAndAcknowledge(id, officerId, policeCode, notes);
    }

    @GetMapping("/responses/history")
    public List<SOSResponse> responseHistory(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId) {
        requirePolice(role);
        return service.policeResponseHistory(officerId);
    }

    @GetMapping("/{id}")
    public Map<String, Object> details(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId) {
        requirePolice(role);
        return service.getPoliceSosDetails(id, officerId);
    }

    @PutMapping("/{id}/acknowledge")
    public SOSRequest acknowledge(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode,
            @RequestBody(required = false) Map<String, String> body) {
        requirePolice(role);
        String notes = body != null ? body.getOrDefault("responseNotes", "") : "";
        return service.policeAcknowledge(id, officerId, policeCode, notes);
    }

    @PutMapping("/{id}/status")
    public SOSRequest updateStatus(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode,
            @RequestBody Map<String, String> body) {
        requirePolice(role);
        return service.policeUpdateStatus(
                id,
                officerId,
                policeCode,
                body.getOrDefault("status", ""),
                body.getOrDefault("responseNotes", "")
        );
    }

    private void requirePolice(String role) {
        if (!"POLICE".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POLICE role required");
        }
    }
}
