package com.velora.incidentservice.controller;

import com.velora.incidentservice.dto.AssignIncidentRequest;
import com.velora.incidentservice.dto.CreateIncidentRequest;
import com.velora.incidentservice.dto.UpdateStatusRequest;
import com.velora.incidentservice.entity.Incident;
import com.velora.incidentservice.entity.InvestigationRecord;
import com.velora.incidentservice.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;

    public IncidentController(IncidentService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "incident-service");
    }

    @GetMapping("/zones")
    public List<Map<String, Object>> zones() {
        return service.listMarkedZones();
    }

    @GetMapping
    public List<Incident> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String phone,
            @RequestHeader(value = "X-Auth-Role", required = false) String authRole,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        if ("USER".equalsIgnoreCase(authRole) && authPhone != null && !authPhone.isBlank()) {
            return service.listIncidents(status, authPhone);
        }
        return service.listIncidents(status, phone);
    }

    @GetMapping("/{id}")
    public Incident getOne(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String authRole,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String authOfficerId) {
        return service.getByIdOrTrackingAuthorized(id, authRole, authPhone, authOfficerId);
    }

    @GetMapping("/{id}/history")
    public List<InvestigationRecord> history(
            @PathVariable String id,
            @RequestHeader(value = "X-Auth-Role", required = false) String authRole,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String authOfficerId) {
        Incident inc = service.getByIdOrTrackingAuthorized(id, authRole, authPhone, authOfficerId);
        return service.getInvestigationHistory(inc.getId());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Incident> createMultipart(
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam(required = false, defaultValue = "INFRASTRUCTURE") String category,
            @RequestParam(required = false, defaultValue = "User provided") String location,
            @RequestParam(required = false, defaultValue = "MEDIUM") String severity,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) String reporterPhone,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        CreateIncidentRequest req = new CreateIncidentRequest();
        req.setTitle(title);
        req.setDescription(description);
        req.setCategory(category);
        req.setLocation(location);
        req.setSeverity(severity);
        req.setLatitude(latitude);
        req.setLongitude(longitude);
        req.setReporterPhone(reporterPhone);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createIncident(req, authPhone, files));
    }

    @PostMapping(value = "/json", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Incident> createJson(
            @Valid @RequestBody CreateIncidentRequest req,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createIncident(req, authPhone, null));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Incident> createJsonDefault(
            @Valid @RequestBody CreateIncidentRequest req,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createIncident(req, authPhone, null));
    }

    @PatchMapping("/{id}/status")
    public Incident updateStatus(@PathVariable String id, @Valid @RequestBody UpdateStatusRequest req) {
        return service.updateStatus(id, req);
    }

    @PutMapping("/{id}/assign")
    public Incident assign(@PathVariable String id, @Valid @RequestBody AssignIncidentRequest req) {
        return service.assignToOfficer(id, req);
    }

    @PutMapping("/{id}/zone")
    public Incident markZone(
            @PathVariable String id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-Auth-Phone", required = false) String adminPhone) {
        return service.markZone(
                id,
                body.getOrDefault("zone", ""),
                body.getOrDefault("zoneNotes", ""),
                adminPhone
        );
    }

    @GetMapping("/attachments/{attachmentId}")
    public ResponseEntity<Resource> downloadAttachment(
            @PathVariable String attachmentId,
            @RequestHeader(value = "X-Auth-Role", required = false) String authRole,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String authOfficerId) {
        Map<String, String> meta = new HashMap<>();
        Resource res = service.loadAttachmentResource(attachmentId, authRole, authPhone, authOfficerId, meta);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(meta.getOrDefault("contentType", "application/octet-stream")))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + meta.getOrDefault("fileName", "file") + "\"")
                .body(res);
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return service.stats();
    }
}
