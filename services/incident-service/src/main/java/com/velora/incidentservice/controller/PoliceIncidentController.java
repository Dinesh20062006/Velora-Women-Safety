package com.velora.incidentservice.controller;

import com.velora.incidentservice.dto.PoliceInvestigationRequest;
import com.velora.incidentservice.entity.Incident;
import com.velora.incidentservice.exception.ApiException;
import com.velora.incidentservice.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/police")
public class PoliceIncidentController {

    private final IncidentService service;

    public PoliceIncidentController(IncidentService service) {
        this.service = service;
    }

    @GetMapping("/incidents")
    public List<Incident> listAssigned(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category) {
        requirePolice(role);
        return service.listAssignedToOfficer(officerId, status, category);
    }

    @GetMapping("/incidents/{id}")
    public Map<String, Object> details(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId) {
        requirePolice(role);
        return service.getPoliceIncidentDetails(id, officerId);
    }

    @PutMapping("/incidents/{id}/accept")
    public Incident accept(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode) {
        requirePolice(role);
        return service.acceptAssignedIncident(id, officerId, policeCode);
    }

    @PutMapping("/incidents/{id}/status")
    public Incident updateStatus(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode,
            @Valid @RequestBody PoliceInvestigationRequest req) {
        requirePolice(role);
        return service.policeUpdateStatus(id, officerId, policeCode, req);
    }

    @PostMapping("/incidents/{id}/notes")
    public Incident addNotes(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Police-Code", required = false) String policeCode,
            @Valid @RequestBody PoliceInvestigationRequest req) {
        requirePolice(role);
        req.setStatus(null);
        return service.policeUpdateStatus(id, officerId, policeCode, req);
    }

    @GetMapping("/cases/history")
    public Map<String, Object> caseHistory(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        requirePolice(role);
        return service.policeCaseHistory(officerId, search, category, status, fromDate, toDate, page, size);
    }

    private void requirePolice(String role) {
        if (!"POLICE".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POLICE role required");
        }
    }
}
