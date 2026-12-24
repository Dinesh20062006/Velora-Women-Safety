package com.velora.incidentservice.service;

import com.velora.incidentservice.dto.AssignIncidentRequest;
import com.velora.incidentservice.dto.CreateIncidentRequest;
import com.velora.incidentservice.dto.PoliceInvestigationRequest;
import com.velora.incidentservice.dto.UpdateStatusRequest;
import com.velora.incidentservice.entity.*;
import com.velora.incidentservice.exception.ApiException;
import com.velora.incidentservice.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.*;

@Service
public class IncidentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> ALLOWED_MIME = Set.of("image/png", "image/jpeg", "image/jpg", "image/webp", "image/gif");

    private final IncidentRepository repo;
    private final IncidentAttachmentRepository attachmentRepo;
    private final IncidentAssignmentRepository assignmentRepo;
    private final InvestigationRecordRepository investigationRepo;
    private final RestClient notificationClient;
    private final Path uploadRoot;

    public IncidentService(
            IncidentRepository repo,
            IncidentAttachmentRepository attachmentRepo,
            IncidentAssignmentRepository assignmentRepo,
            InvestigationRecordRepository investigationRepo,
            @Value("${velora.services.notification-url}") String notificationServiceUrl,
            @Value("${velora.upload.dir:./uploads/incidents}") String uploadDir) {
        this.repo = repo;
        this.attachmentRepo = attachmentRepo;
        this.assignmentRepo = assignmentRepo;
        this.investigationRepo = investigationRepo;
        this.notificationClient = RestClient.builder().baseUrl(notificationServiceUrl).build();
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize incident upload directory", e);
        }
    }

    public List<Incident> listIncidents(String statusStr, String phone) {
        IncidentStatus parsedStatus = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                parsedStatus = IncidentStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (Exception e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid incident status: " + statusStr);
            }
        }
        if (phone != null && !phone.isBlank() && parsedStatus != null) {
            return repo.findByReporterPhoneAndStatusOrderByCreatedAtDesc(phone.trim(), parsedStatus);
        }
        if (phone != null && !phone.isBlank()) {
            return repo.findByReporterPhoneOrderByCreatedAtDesc(phone.trim());
        }
        if (parsedStatus != null) {
            return repo.findByStatusOrderByCreatedAtDesc(parsedStatus);
        }
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public Incident getByIdOrTrackingAuthorized(String idOrTracking, String authRole, String authPhone, String authOfficerId) {
        Incident incident = getByIdOrTracking(idOrTracking);
        enforceAccess(incident, authRole, authPhone, authOfficerId);
        return incident;
    }

    public Incident getByIdOrTracking(String idOrTracking) {
        return repo.findById(idOrTracking)
                .or(() -> repo.findByTrackingId(idOrTracking))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Incident not found"));
    }

    public List<InvestigationRecord> getInvestigationHistory(String incidentId) {
        return investigationRepo.findByIncidentIdOrderByCreatedAtDesc(incidentId);
    }

    public Incident createIncident(CreateIncidentRequest req, String authPhone, List<MultipartFile> files) {
        Incident incident = new Incident();
        incident.setTrackingId(generateTrackingId());
        incident.setTitle(req.getTitle().trim());
        incident.setDescription(req.getDescription().trim());
        incident.setCategory(req.getCategory() != null && !req.getCategory().isBlank()
                ? req.getCategory().trim().toUpperCase() : "INFRASTRUCTURE");
        incident.setLocation(req.getLocation() != null && !req.getLocation().isBlank()
                ? req.getLocation().trim() : "User provided");
        incident.setSeverity(req.getSeverity() != null && !req.getSeverity().isBlank()
                ? req.getSeverity().trim().toUpperCase() : "MEDIUM");
        incident.setLatitude(req.getLatitude());
        incident.setLongitude(req.getLongitude());
        String phone = req.getReporterPhone() != null && !req.getReporterPhone().isBlank()
                ? req.getReporterPhone().trim()
                : (authPhone != null ? authPhone.trim() : "");
        incident.setReporterPhone(phone);
        incident.setStatus(IncidentStatus.SUBMITTED);

        if (files != null) {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    storeAttachment(incident, file);
                }
            }
        }

        Incident saved = repo.save(incident);
        notifyRecipient(phone, "USER", saved.getTrackingId(),
                "Incident Submitted (" + saved.getTrackingId() + ")",
                "INCIDENT_SUBMITTED",
                "Your incident '" + saved.getTitle() + "' at " + saved.getLocation() + " was submitted (Tracking ID: " + saved.getTrackingId() + ").");
        return saved;
    }

    public Incident updateStatus(String idOrTracking, UpdateStatusRequest req) {
        IncidentStatus nextStatus;
        try {
            nextStatus = IncidentStatus.valueOf(req.getStatus().trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid incident status");
        }

        Incident incident = getByIdOrTracking(idOrTracking);
        String prev = incident.getStatus().name();
        incident.setStatus(nextStatus);
        if (req.getAdminNotes() != null) {
            incident.setAdminNotes(req.getAdminNotes().trim());
        }
        incident.setUpdatedAt(Instant.now());
        Incident saved = repo.save(incident);

        recordHistory(saved, "ADMIN", "ADMIN", "Admin status update",
                req.getAdminNotes() != null ? req.getAdminNotes().trim() : "", prev, nextStatus.name());

        notifyRecipient(saved.getReporterPhone(), "USER", saved.getTrackingId(),
                "Incident Update (" + saved.getTrackingId() + ")",
                "INCIDENT_STATUS",
                "Incident '" + saved.getTitle() + "' status updated to " + nextStatus.name() + ".");
        return saved;
    }

    @Transactional
    public Incident assignToOfficer(String idOrTracking, AssignIncidentRequest req) {
        Incident incident = getByIdOrTracking(idOrTracking);
        String prevStatus = incident.getStatus().name();
        boolean isReassignment = incident.getAssignedOfficerId() != null
                && !incident.getAssignedOfficerId().equals(req.getPoliceOfficerId());

        List<IncidentAssignment> existing = assignmentRepo.findByIncidentIdOrderByAssignedAtDesc(incident.getId());
        for (IncidentAssignment a : existing) {
            if ("ASSIGNED".equals(a.getAssignmentStatus()) || "ACCEPTED".equals(a.getAssignmentStatus())) {
                a.setAssignmentStatus("REASSIGNED");
                assignmentRepo.save(a);
            }
        }

        IncidentAssignment assignment = new IncidentAssignment();
        assignment.setIncident(incident);
        assignment.setPoliceOfficerId(req.getPoliceOfficerId().trim());
        assignment.setOfficialPoliceId(req.getOfficialPoliceId().trim());
        assignment.setOfficerName(req.getOfficerName().trim());
        assignment.setAssignedBy(req.getAssignedBy() != null ? req.getAssignedBy().trim() : "ADMIN");
        assignment.setAssignmentStatus("ASSIGNED");
        assignmentRepo.save(assignment);

        incident.setAssignedOfficerId(req.getPoliceOfficerId().trim());
        incident.setAssignedOfficialPoliceId(req.getOfficialPoliceId().trim());
        incident.setAssignedOfficerName(req.getOfficerName().trim());
        incident.setAssignedOfficerPhone(req.getOfficerPhone() != null ? req.getOfficerPhone().trim() : "");
        if (incident.getStatus() == IncidentStatus.SUBMITTED || incident.getStatus() == IncidentStatus.UNDER_REVIEW) {
            incident.setStatus(IncidentStatus.ASSIGNED);
        }
        incident.setUpdatedAt(Instant.now());
        Incident saved = repo.save(incident);

        InvestigationRecord rec = new InvestigationRecord();
        rec.setIncident(saved);
        rec.setPoliceOfficerId(req.getPoliceOfficerId().trim());
        rec.setOfficialPoliceId(req.getOfficialPoliceId().trim());
        rec.setActionDescription(isReassignment ? "Case reassigned by Admin" : "Case assigned to officer by Admin");
        rec.setNotes("Assigned to " + req.getOfficerName() + " (" + req.getOfficialPoliceId() + ")");
        rec.setPreviousStatus(prevStatus);
        rec.setNewStatus(saved.getStatus().name());
        investigationRepo.save(rec);

        if (!saved.getAssignedOfficerPhone().isBlank()) {
            notifyRecipient(saved.getAssignedOfficerPhone(), "POLICE", saved.getTrackingId(),
                    isReassignment ? "Case Reassigned: " + saved.getTrackingId() : "New Incident Assigned: " + saved.getTrackingId(),
                    isReassignment ? "CASE_REASSIGNMENT" : "NEW_ASSIGNMENT",
                    "Incident '" + saved.getTitle() + "' at " + saved.getLocation() + " (" + saved.getSeverity() + ") assigned to you.");
        }

        notifyRecipient(saved.getReporterPhone(), "USER", saved.getTrackingId(),
                "Case Assigned (" + saved.getTrackingId() + ")",
                "INCIDENT_STATUS",
                "Your incident '" + saved.getTitle() + "' has been assigned for review.");

        return saved;
    }

    // ---- Police Operations (scoped strictly to assigned officer) ----

    public List<Incident> listAssignedToOfficer(String officerId, String statusStr, String category) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        String oid = officerId.trim();
        Map<String, Incident> combined = new LinkedHashMap<>();
        repo.findByAssignedOfficerIdOrderByCreatedAtDesc(oid).forEach(i -> combined.put(i.getId(), i));
        repo.findByStatusOrderByCreatedAtDesc(IncidentStatus.SUBMITTED).stream()
                .filter(i -> i.getAssignedOfficerId() == null || i.getAssignedOfficerId().isBlank())
                .forEach(i -> combined.putIfAbsent(i.getId(), i));

        return combined.values().stream()
                .filter(i -> statusStr == null || statusStr.isBlank() || i.getStatus().name().equalsIgnoreCase(statusStr.trim()))
                .filter(i -> category == null || category.isBlank() || i.getCategory().equalsIgnoreCase(category.trim()))
                .toList();
    }

    public Map<String, Object> getPoliceIncidentDetails(String idOrTracking, String officerId) {
        Incident inc = getAssignedOrUnassignedSubmittedForOfficer(idOrTracking, officerId);
        List<IncidentAssignment> assignments = assignmentRepo.findByIncidentIdOrderByAssignedAtDesc(inc.getId());
        List<InvestigationRecord> history = investigationRepo.findByIncidentIdOrderByCreatedAtDesc(inc.getId());
        return Map.of(
                "incident", inc,
                "assignments", assignments,
                "investigationHistory", history
        );
    }

    @Transactional
    public Incident acceptAssignedIncident(String idOrTracking, String officerId, String officialPoliceId) {
        Incident inc = getAssignedOrUnassignedSubmittedForOfficer(idOrTracking, officerId);
        String prev = inc.getStatus().name();
        String badge = officialPoliceId != null && !officialPoliceId.isBlank() ? officialPoliceId : officerId;

        if (inc.getAssignedOfficerId() == null || inc.getAssignedOfficerId().isBlank()) {
            inc.setAssignedOfficerId(officerId);
            inc.setAssignedOfficialPoliceId(badge);
            inc.setAssignedOfficerName("Officer " + badge);
            IncidentAssignment assignment = new IncidentAssignment();
            assignment.setIncident(inc);
            assignment.setPoliceOfficerId(officerId);
            assignment.setOfficialPoliceId(badge);
            assignment.setOfficerName("Officer " + badge);
            assignment.setAssignedBy("SELF_ACCEPTED");
            assignment.setAssignmentStatus("ACCEPTED");
            assignmentRepo.save(assignment);
        } else {
            List<IncidentAssignment> assignments = assignmentRepo.findByIncidentIdOrderByAssignedAtDesc(inc.getId());
            for (IncidentAssignment a : assignments) {
                if (officerId.equals(a.getPoliceOfficerId()) && "ASSIGNED".equals(a.getAssignmentStatus())) {
                    a.setAssignmentStatus("ACCEPTED");
                    assignmentRepo.save(a);
                }
            }
        }

        inc.setPoliceAccepted(true);
        inc.setStatus(IncidentStatus.INVESTIGATION_IN_PROGRESS);
        inc.setUpdatedAt(Instant.now());
        Incident saved = repo.save(inc);

        recordHistory(saved, officerId, badge,
                "Police accepted complaint & forwarded to Admin for zone marking",
                "Verified by police unit; ready for Admin Red/Yellow/Green zone classification",
                prev, saved.getStatus().name());

        notifyRecipient(saved.getReporterPhone(), "USER", saved.getTrackingId(),
                "Complaint Accepted by Police (" + saved.getTrackingId() + ")",
                "INCIDENT_STATUS",
                "Police accepted '" + saved.getTitle() + "' and escalated location for Admin zone marking.");
        return saved;
    }

    @Transactional
    public Incident markZone(String idOrTracking, String rawZone, String zoneNotes, String adminActor) {
        String z = rawZone == null ? "" : rawZone.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("RED", "YELLOW", "GREEN", "NONE", "").contains(z)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Zone must be RED, YELLOW, GREEN, or NONE");
        }
        String finalZone = "NONE".equals(z) ? "" : z;
        Incident inc = getByIdOrTracking(idOrTracking);
        String prev = inc.getStatus().name();
        inc.setZone(finalZone);
        if (zoneNotes != null) {
            inc.setZoneNotes(zoneNotes.trim());
        }
        inc.setUpdatedAt(Instant.now());
        Incident saved = repo.save(inc);

        recordHistory(saved, adminActor != null && !adminActor.isBlank() ? adminActor : "ADMIN", "ADMIN",
                "Admin marked location zone: " + (finalZone.isEmpty() ? "CLEARED" : finalZone + " ZONE"),
                saved.getZoneNotes(), prev, saved.getStatus().name());

        if (!finalZone.isEmpty()) {
            notifyRecipient(saved.getReporterPhone(), "USER", saved.getTrackingId(),
                    "Safety Zone Marked: " + finalZone + " ZONE",
                    "ZONE_UPDATE",
                    "Location '" + saved.getLocation() + "' (" + saved.getTrackingId() + ") was marked as " + finalZone + " ZONE.");
            if (saved.getAssignedOfficerPhone() != null && !saved.getAssignedOfficerPhone().isBlank()) {
                notifyRecipient(saved.getAssignedOfficerPhone(), "POLICE", saved.getTrackingId(),
                        "Admin Marked " + finalZone + " ZONE (" + saved.getTrackingId() + ")",
                        "ZONE_UPDATE",
                        "Admin classified '" + saved.getLocation() + "' as " + finalZone + " ZONE.");
            }
        }
        return saved;
    }

    public List<Map<String, Object>> listMarkedZones() {
        return repo.findAllByOrderByCreatedAtDesc().stream()
                .filter(i -> i.getZone() != null && Set.of("RED", "YELLOW", "GREEN").contains(i.getZone()))
                .filter(i -> i.getLatitude() != null && i.getLongitude() != null)
                .map(i -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", i.getId());
                    m.put("trackingId", i.getTrackingId());
                    m.put("title", i.getTitle());
                    m.put("category", i.getCategory());
                    m.put("location", i.getLocation());
                    m.put("latitude", i.getLatitude());
                    m.put("longitude", i.getLongitude());
                    m.put("zone", i.getZone());
                    m.put("zoneNotes", i.getZoneNotes());
                    m.put("severity", i.getSeverity());
                    m.put("status", i.getStatus().name());
                    m.put("policeAccepted", i.isPoliceAccepted());
                    return m;
                })
                .toList();
    }

    @Transactional
    public Incident policeUpdateStatus(String idOrTracking, String officerId, String officialPoliceId, PoliceInvestigationRequest req) {
        Incident inc = getAssignedIncidentForOfficer(idOrTracking, officerId);
        String prev = inc.getStatus().name();
        IncidentStatus nextStatus = inc.getStatus();

        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            try {
                nextStatus = IncidentStatus.valueOf(req.getStatus().trim().toUpperCase());
            } catch (Exception e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status");
            }
            if (!Set.of(
                    IncidentStatus.UNDER_REVIEW,
                    IncidentStatus.INVESTIGATION_IN_PROGRESS,
                    IncidentStatus.ACTION_TAKEN,
                    IncidentStatus.RESOLVED,
                    IncidentStatus.CLOSED
            ).contains(nextStatus)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Police can only transition to UNDER_REVIEW, INVESTIGATION_IN_PROGRESS, ACTION_TAKEN, RESOLVED, or CLOSED");
            }
            inc.setStatus(nextStatus);
        }

        inc.setUpdatedAt(Instant.now());
        Incident saved = repo.save(inc);

        if (nextStatus == IncidentStatus.RESOLVED || nextStatus == IncidentStatus.CLOSED) {
            for (IncidentAssignment a : assignmentRepo.findByIncidentIdOrderByAssignedAtDesc(saved.getId())) {
                if (officerId.equals(a.getPoliceOfficerId()) && !"REASSIGNED".equals(a.getAssignmentStatus())) {
                    a.setAssignmentStatus("COMPLETED");
                    assignmentRepo.save(a);
                }
            }
        }

        recordHistory(saved, officerId, officialPoliceId != null ? officialPoliceId : officerId,
                req.getActionDescription().trim(), req.getNotes() != null ? req.getNotes().trim() : "",
                prev, saved.getStatus().name());

        notifyRecipient(saved.getReporterPhone(), "USER", saved.getTrackingId(),
                "Case Status Update (" + saved.getTrackingId() + ")",
                "INCIDENT_STATUS",
                "Incident '" + saved.getTitle() + "' updated to " + saved.getStatus().name() + ": " + req.getActionDescription().trim());

        return saved;
    }

    public Map<String, Object> policeCaseHistory(
            String officerId,
            String search,
            String category,
            String status,
            String fromDate,
            String toDate,
            int page,
            int size) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        Instant from = parseInstantOrNull(fromDate, false);
        Instant to = parseInstantOrNull(toDate, true);

        List<Incident> filtered = repo.findByAssignedOfficerIdOrderByCreatedAtDesc(officerId.trim()).stream()
                .filter(i -> search == null || search.isBlank()
                        || i.getTrackingId().toLowerCase().contains(search.trim().toLowerCase())
                        || i.getId().toLowerCase().contains(search.trim().toLowerCase())
                        || i.getTitle().toLowerCase().contains(search.trim().toLowerCase()))
                .filter(i -> category == null || category.isBlank() || i.getCategory().equalsIgnoreCase(category.trim()))
                .filter(i -> status == null || status.isBlank() || i.getStatus().name().equalsIgnoreCase(status.trim()))
                .filter(i -> from == null || !i.getCreatedAt().isBefore(from))
                .filter(i -> to == null || !i.getCreatedAt().isAfter(to))
                .toList();

        int safeSize = Math.max(1, Math.min(50, size));
        int safePage = Math.max(0, page);
        int start = Math.min(safePage * safeSize, filtered.size());
        int end = Math.min(start + safeSize, filtered.size());

        List<InvestigationRecord> actionHistory = investigationRepo.findByPoliceOfficerIdOrderByCreatedAtDesc(officerId.trim());

        return Map.of(
                "items", filtered.subList(start, end),
                "total", filtered.size(),
                "page", safePage,
                "size", safeSize,
                "totalPages", (int) Math.ceil((double) filtered.size() / safeSize),
                "actionHistory", actionHistory
        );
    }

    @Transactional(readOnly = true)
    public Resource loadAttachmentResource(
            String attachmentId,
            String authRole,
            String authPhone,
            String authOfficerId,
            Map<String, String> metaOut) {
        IncidentAttachment att = attachmentRepo.findById(attachmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attachment not found"));
        enforceAccess(att.getIncident(), authRole, authPhone, authOfficerId);

        try {
            Path filePath = Paths.get(att.getStoragePath()).normalize();
            if (!filePath.startsWith(uploadRoot)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Invalid attachment path");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Attachment file missing");
            }
            metaOut.put("fileName", att.getFileName());
            metaOut.put("contentType", att.getContentType());
            return resource;
        } catch (ApiException ae) {
            throw ae;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read attachment");
        }
    }

    public Map<String, Object> stats() {
        List<Incident> all = repo.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (IncidentStatus st : IncidentStatus.values()) {
            byStatus.put(st.name(), 0L);
        }
        for (Incident i : all) {
            byStatus.merge(i.getStatus().name(), 1L, Long::sum);
            byCategory.merge(i.getCategory(), 1L, Long::sum);
        }
        return Map.of("total", all.size(), "byStatus", byStatus, "byCategory", byCategory);
    }

    private Incident getAssignedOrUnassignedSubmittedForOfficer(String idOrTracking, String officerId) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        Incident inc = getByIdOrTracking(idOrTracking);
        boolean isUnassignedSubmitted = (inc.getAssignedOfficerId() == null || inc.getAssignedOfficerId().isBlank())
                && inc.getStatus() == IncidentStatus.SUBMITTED;
        if (!isUnassignedSubmitted && !officerId.equals(inc.getAssignedOfficerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: incident is not assigned to your officer account");
        }
        return inc;
    }

    private Incident getAssignedIncidentForOfficer(String idOrTracking, String officerId) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        Incident inc = getByIdOrTracking(idOrTracking);
        if (!officerId.equals(inc.getAssignedOfficerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: incident is not assigned to your officer account");
        }
        return inc;
    }

    private void enforceAccess(Incident incident, String authRole, String authPhone, String authOfficerId) {
        if (authRole == null || authRole.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required to access incident details or evidence");
        }
        String role = authRole.trim().toUpperCase();
        if ("ADMIN".equals(role)) {
            return;
        }
        if ("POLICE".equals(role)) {
            if (authOfficerId != null && authOfficerId.equals(incident.getAssignedOfficerId())) {
                return;
            }
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: incident is not assigned to you");
        }
        if ("USER".equals(role)) {
            if (authPhone != null && authPhone.equals(incident.getReporterPhone())) {
                return;
            }
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: you may only view your own incident reports");
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
    }

    private Instant parseInstantOrNull(String dateStr, boolean endOfDay) {
        if (dateStr == null || dateStr.isBlank()) return null;
        try {
            return Instant.parse(dateStr.trim() + (endOfDay ? "T23:59:59Z" : "T00:00:00Z"));
        } catch (Exception ignored) {
            return null;
        }
    }

    private void storeAttachment(Incident incident, MultipartFile file) {
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_MIME.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PNG, JPEG, WEBP, or GIF images are allowed");
        }
        String original = StringUtils.cleanPath(Objects.requireNonNullElse(file.getOriginalFilename(), "evidence.jpg"));
        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedName = UUID.randomUUID() + "_" + safeName;
        Path target = uploadRoot.resolve(storedName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }
        try {
            Files.copy(file.getInputStream(), target);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store image upload");
        }
        IncidentAttachment att = new IncidentAttachment();
        att.setIncident(incident);
        att.setFileName(safeName);
        att.setContentType(contentType);
        att.setFileSize(file.getSize());
        att.setStoragePath(target.toString());
        incident.getAttachments().add(att);
    }

    private void recordHistory(Incident incident, String officerId, String officialPoliceId,
                               String action, String notes, String prevStatus, String newStatus) {
        InvestigationRecord rec = new InvestigationRecord();
        rec.setIncident(incident);
        rec.setPoliceOfficerId(officerId);
        rec.setOfficialPoliceId(officialPoliceId);
        rec.setActionDescription(action);
        rec.setNotes(notes);
        rec.setPreviousStatus(prevStatus);
        rec.setNewStatus(newStatus);
        investigationRepo.save(rec);
    }

    private String generateTrackingId() {
        return "VEL-INC-" + String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    private void notifyRecipient(String phone, String recipientRole, String relatedIncidentId, String title, String type, String message) {
        if (phone == null || phone.isBlank()) return;
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("phone", phone);
            body.put("recipientRole", recipientRole);
            body.put("relatedIncidentId", relatedIncidentId != null ? relatedIncidentId : "");
            body.put("title", title);
            body.put("type", type);
            body.put("channel", "IN_APP");
            body.put("message", message);
            notificationClient.post()
                    .uri("/api/notifications")
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }
    }
}
