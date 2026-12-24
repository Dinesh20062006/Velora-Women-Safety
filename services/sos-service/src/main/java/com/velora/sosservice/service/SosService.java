package com.velora.sosservice.service;

import com.velora.sosservice.dto.TriggerSosRequest;
import com.velora.sosservice.entity.SOSRequest;
import com.velora.sosservice.entity.SOSResponse;
import com.velora.sosservice.entity.SosStatus;
import com.velora.sosservice.exception.ApiException;
import com.velora.sosservice.repository.SosRequestRepository;
import com.velora.sosservice.repository.SosResponseRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.*;

@Service
public class SosService {

    private static final List<SosStatus> ACTIVE_STATUSES = List.of(
            SosStatus.NEW, SosStatus.ACKNOWLEDGED, SosStatus.OFFICER_ASSIGNED, SosStatus.RESPONDING
    );

    private final SosRequestRepository repo;
    private final SosResponseRepository responseRepo;
    private final RestClient userClient;
    private final RestClient notificationClient;

    public SosService(
            SosRequestRepository repo,
            SosResponseRepository responseRepo,
            @Value("${velora.services.user-url}") String userServiceUrl,
            @Value("${velora.services.notification-url}") String notificationServiceUrl) {
        this.repo = repo;
        this.responseRepo = responseRepo;
        this.userClient = RestClient.builder().baseUrl(userServiceUrl).build();
        this.notificationClient = RestClient.builder().baseUrl(notificationServiceUrl).build();
    }

    public List<SOSRequest> listAll() {
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public List<SOSRequest> listByUser(String phone) {
        return repo.findByPhoneOrderByCreatedAtDesc(phone);
    }

    public Map<String, Object> triggerSos(TriggerSosRequest req, String authPhone) {
        String phone = req.getPhone() != null && !req.getPhone().isBlank()
                ? req.getPhone().trim()
                : (authPhone != null ? authPhone.trim() : "");
        if (phone.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone number is required for SOS");
        }

        repo.findTopByPhoneAndStatusInOrderByCreatedAtDesc(phone, ACTIVE_STATUSES).ifPresent(existing -> {
            if (existing.getCreatedAt().isAfter(Instant.now().minusSeconds(60))) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "An active SOS request (" + existing.getId() + ") was already triggered within the last 60 seconds");
            }
        });

        SOSRequest sos = new SOSRequest();
        sos.setPhone(phone);
        sos.setLatitude(req.getLatitude());
        sos.setLongitude(req.getLongitude());
        sos.setNotes(req.getNotes() != null && !req.getNotes().isBlank() ? req.getNotes().trim() : "Emergency SOS triggered");
        sos.setStatus(SosStatus.NEW);

        List<Map<String, Object>> contacts = fetchContacts(phone);
        Map<String, Object> dispatch = dispatchNotifications(sos, contacts);
        int notified = ((Number) dispatch.getOrDefault("dispatchedCount", 0)).intValue();
        String dispatchMode = String.valueOf(dispatch.getOrDefault("dispatchMode", "DEV_MODE_RECORDED"));

        sos.setNotifiedContactsCount(notified);
        sos.setDispatchMode(dispatchMode);
        SOSRequest saved = repo.save(sos);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("id", saved.getId());
        response.put("phone", saved.getPhone());
        response.put("latitude", saved.getLatitude());
        response.put("longitude", saved.getLongitude());
        response.put("notes", saved.getNotes());
        response.put("status", saved.getStatus().name());
        response.put("notifiedContactsCount", saved.getNotifiedContactsCount());
        response.put("dispatchMode", saved.getDispatchMode());
        response.put("authorizedForPolice", saved.isAuthorizedForPolice());
        response.put("createdAt", saved.getCreatedAt());
        response.put("disclaimer", "SOS recorded only; police/emergency services are NOT contacted automatically unless an authorized officer dispatch occurs. In immediate danger, call 112 / 911 directly.");
        return response;
    }

    public SOSRequest updateStatus(String id, String statusStr) {
        SosStatus next;
        try {
            next = SosStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Allowed SOS statuses: NEW, ACKNOWLEDGED, OFFICER_ASSIGNED, RESPONDING, RESOLVED, CLOSED, CANCELLED");
        }
        SOSRequest sos = repo.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SOS request not found"));
        sos.setStatus(next);
        sos.setUpdatedAt(Instant.now());
        if (next == SosStatus.RESOLVED || next == SosStatus.CLOSED || next == SosStatus.CANCELLED) {
            sos.setResolvedAt(Instant.now());
        }
        return repo.save(sos);
    }

    @Transactional
    public SOSRequest assignToOfficer(String sosId, String officerId, String officialPoliceId, String officerName, String officerPhone) {
        SOSRequest sos = repo.findById(sosId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SOS request not found"));
        sos.setAssignedOfficerId(officerId);
        sos.setAssignedOfficialPoliceId(officialPoliceId);
        sos.setAssignedOfficerName(officerName);
        sos.setAssignedOfficerPhone(officerPhone);
        sos.setAuthorizedForPolice(true);
        sos.setStatus(SosStatus.OFFICER_ASSIGNED);
        sos.setDispatchMode("OFFICIALLY_DISPATCHED_TO_OFFICER");
        sos.setUpdatedAt(Instant.now());
        SOSRequest saved = repo.save(sos);

        if (officerPhone != null && !officerPhone.isBlank()) {
            notifyUser(officerPhone, "POLICE", saved.getId(),
                    "Authorized SOS Alert Assigned",
                    "AUTHORIZED_SOS",
                    "Emergency SOS (" + saved.getId() + ") at (" + saved.getLatitude() + ", " + saved.getLongitude() + ") assigned to you.");
        }
        notifyUser(saved.getPhone(), "USER", saved.getId(),
                "Officer Assigned to Your SOS",
                "SOS_ALERT",
                "Your SOS alert has been assigned to Officer " + officerName + " (" + officialPoliceId + ").");
        return saved;
    }

    // ---- Police SOS Operations (strictly authorized/assigned SOS only) ----

    public List<SOSRequest> listAuthorizedForOfficer(String officerId) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        return repo.findByAssignedOfficerIdAndAuthorizedForPoliceTrueOrderByCreatedAtDesc(officerId.trim());
    }

    public List<Map<String, Object>> listNearbyActiveSos(Double lat, Double lng, Double radiusKm) {
        double maxKm = radiusKm != null && radiusKm > 0 ? radiusKm : 50.0;
        List<Map<String, Object>> out = new ArrayList<>();
        for (SOSRequest s : repo.findAllByOrderByCreatedAtDesc()) {
            if (!ACTIVE_STATUSES.contains(s.getStatus())) continue;
            Double dist = (lat != null && lng != null && s.getLatitude() != null && s.getLongitude() != null)
                    ? haversineKm(lat, lng, s.getLatitude(), s.getLongitude())
                    : null;
            if (dist != null && dist > maxKm) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("latitude", s.getLatitude());
            m.put("longitude", s.getLongitude());
            m.put("status", s.getStatus().name());
            m.put("dispatchMode", s.getDispatchMode());
            m.put("assignedOfficerId", s.getAssignedOfficerId());
            m.put("assignedOfficialPoliceId", s.getAssignedOfficialPoliceId());
            m.put("assignedOfficerName", s.getAssignedOfficerName());
            m.put("createdAt", s.getCreatedAt());
            m.put("distanceKm", dist != null ? Math.round(dist * 100.0) / 100.0 : null);
            out.add(m);
        }
        out.sort(Comparator.comparing(m -> m.get("distanceKm") != null ? ((Number) m.get("distanceKm")).doubleValue() : Double.MAX_VALUE));
        return out;
    }

    @Transactional
    public SOSRequest policeClaimAndAcknowledge(String sosId, String officerId, String officialPoliceId, String notes) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        SOSRequest sos = repo.findById(sosId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SOS request not found"));
        if (sos.getAssignedOfficerId() != null && !sos.getAssignedOfficerId().isBlank() && !officerId.equals(sos.getAssignedOfficerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "SOS alert is already claimed by another officer");
        }
        String badge = officialPoliceId != null && !officialPoliceId.isBlank() ? officialPoliceId : officerId;
        sos.setAssignedOfficerId(officerId);
        sos.setAssignedOfficialPoliceId(badge);
        if (sos.getAssignedOfficerName() == null || sos.getAssignedOfficerName().isBlank()) {
            sos.setAssignedOfficerName("Officer " + badge);
        }
        sos.setAuthorizedForPolice(true);
        sos.setDispatchMode("OFFICIALLY_DISPATCHED_TO_OFFICER");
        sos.setStatus(SosStatus.ACKNOWLEDGED);
        sos.setUpdatedAt(Instant.now());
        SOSRequest saved = repo.save(sos);

        SOSResponse resp = new SOSResponse();
        resp.setSos(saved);
        resp.setPoliceOfficerId(officerId);
        resp.setOfficialPoliceId(badge);
        resp.setResponseStatus(SosStatus.ACKNOWLEDGED.name());
        resp.setResponseNotes(notes != null && !notes.isBlank() ? notes.trim() : "Nearby SOS claimed and acknowledged by officer");
        responseRepo.save(resp);

        notifyUser(saved.getPhone(), "USER", saved.getId(),
                "Police Officer Responding to Your SOS",
                "SOS_ALERT",
                "Officer " + badge + " claimed and acknowledged your SOS location.");
        return saved;
    }

    private double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    public Map<String, Object> getPoliceSosDetails(String sosId, String officerId) {
        SOSRequest sos = getAuthorizedSosForOfficer(sosId, officerId);
        List<SOSResponse> responses = responseRepo.findBySosIdOrderByUpdatedAtDesc(sos.getId());
        return Map.of("sos", sos, "responses", responses);
    }

    @Transactional
    public SOSRequest policeAcknowledge(String sosId, String officerId, String officialPoliceId, String notes) {
        SOSRequest sos = getAuthorizedSosForOfficer(sosId, officerId);
        sos.setStatus(SosStatus.ACKNOWLEDGED);
        sos.setUpdatedAt(Instant.now());
        SOSRequest saved = repo.save(sos);

        SOSResponse resp = new SOSResponse();
        resp.setSos(saved);
        resp.setPoliceOfficerId(officerId);
        resp.setOfficialPoliceId(officialPoliceId != null ? officialPoliceId : officerId);
        resp.setResponseStatus(SosStatus.ACKNOWLEDGED.name());
        resp.setResponseNotes(notes != null && !notes.isBlank() ? notes.trim() : "Alert acknowledged by assigned officer");
        responseRepo.save(resp);

        notifyUser(saved.getPhone(), "USER", saved.getId(),
                "SOS Acknowledged",
                "SOS_ALERT",
                "Officer " + (saved.getAssignedOfficerName() != null ? saved.getAssignedOfficerName() : officialPoliceId)
                        + " acknowledged your SOS alert.");
        return saved;
    }

    @Transactional
    public SOSRequest policeUpdateStatus(String sosId, String officerId, String officialPoliceId, String statusStr, String notes) {
        SOSRequest sos = getAuthorizedSosForOfficer(sosId, officerId);
        SosStatus next;
        try {
            next = SosStatus.valueOf(statusStr.trim().toUpperCase());
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Allowed police SOS statuses: ACKNOWLEDGED, OFFICER_ASSIGNED, RESPONDING, RESOLVED, CLOSED");
        }
        if (next == SosStatus.NEW || next == SosStatus.CANCELLED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Officers cannot set SOS status to NEW or CANCELLED");
        }

        sos.setStatus(next);
        sos.setUpdatedAt(Instant.now());
        if (next == SosStatus.RESOLVED || next == SosStatus.CLOSED) {
            sos.setResolvedAt(Instant.now());
        }
        SOSRequest saved = repo.save(sos);

        SOSResponse resp = new SOSResponse();
        resp.setSos(saved);
        resp.setPoliceOfficerId(officerId);
        resp.setOfficialPoliceId(officialPoliceId != null ? officialPoliceId : officerId);
        resp.setResponseStatus(next.name());
        resp.setResponseNotes(notes != null ? notes.trim() : "");
        responseRepo.save(resp);

        notifyUser(saved.getPhone(), "USER", saved.getId(),
                "SOS Status Update: " + next.name(),
                "SOS_ALERT",
                "Your SOS alert status is now " + next.name() + (notes != null && !notes.isBlank() ? " — " + notes.trim() : "."));
        return saved;
    }

    public List<SOSResponse> policeResponseHistory(String officerId) {
        return responseRepo.findByPoliceOfficerIdOrderByUpdatedAtDesc(officerId);
    }

    public Map<String, Object> stats() {
        List<SOSRequest> all = repo.findAll();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (SosStatus st : SosStatus.values()) {
            byStatus.put(st.name(), 0L);
        }
        for (SOSRequest s : all) {
            byStatus.merge(s.getStatus().name(), 1L, Long::sum);
        }
        return Map.of("total", all.size(), "byStatus", byStatus);
    }

    private SOSRequest getAuthorizedSosForOfficer(String sosId, String officerId) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        SOSRequest sos = repo.findById(sosId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SOS request not found"));
        if (!sos.isAuthorizedForPolice() || !officerId.equals(sos.getAssignedOfficerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied: SOS alert is not authorized for your officer account");
        }
        return sos;
    }

    private List<Map<String, Object>> fetchContacts(String phone) {
        try {
            List<Map<String, Object>> list = userClient.get()
                    .uri("/api/users/{phone}/contacts", phone)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return list != null ? list : List.of();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> dispatchNotifications(SOSRequest sos, List<Map<String, Object>> contacts) {
        try {
            Map<String, Object> payload = Map.of(
                    "phone", sos.getPhone(),
                    "latitude", sos.getLatitude(),
                    "longitude", sos.getLongitude(),
                    "notes", sos.getNotes(),
                    "contacts", contacts
            );
            Map<String, Object> res = notificationClient.post()
                    .uri("/api/notifications/sos-dispatch")
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            return res != null ? res : Map.of("dispatchedCount", 0, "dispatchMode", "DEV_MODE_RECORDED");
        } catch (Exception ignored) {
            return Map.of("dispatchedCount", 0, "dispatchMode", "NOTIFICATION_UNAVAILABLE");
        }
    }

    private void notifyUser(String phone, String role, String sosId, String title, String type, String message) {
        if (phone == null || phone.isBlank()) return;
        try {
            notificationClient.post()
                    .uri("/api/notifications")
                    .body(Map.of(
                            "phone", phone,
                            "recipientRole", role,
                            "relatedSosId", sosId,
                            "title", title,
                            "type", type,
                            "channel", "IN_APP",
                            "message", message
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }
    }
}
