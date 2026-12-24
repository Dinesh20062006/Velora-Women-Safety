package com.velora.adminservice.service;

import com.velora.adminservice.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;

@Service
public class AdminAggregationService {

    private static final Set<String> ACTIVE_SOS = Set.of("NEW", "ACKNOWLEDGED", "OFFICER_ASSIGNED", "RESPONDING", "ACTIVE");
    private static final Set<String> CLOSED_INC = Set.of("RESOLVED", "CLOSED", "REJECTED");
    private static final Set<String> RESOLVED_INC = Set.of("RESOLVED", "CLOSED");

    private final RestClient http;
    private final String authUrl, userUrl, incidentUrl, sosUrl, routeUrl, chatbotUrl, notificationUrl, mlUrl;

    public AdminAggregationService(
            @Value("${velora.services.auth-url}") String authUrl,
            @Value("${velora.services.user-url}") String userUrl,
            @Value("${velora.services.incident-url}") String incidentUrl,
            @Value("${velora.services.sos-url}") String sosUrl,
            @Value("${velora.services.route-url}") String routeUrl,
            @Value("${velora.services.chatbot-url}") String chatbotUrl,
            @Value("${velora.services.notification-url}") String notificationUrl,
            @Value("${velora.services.ml-url}") String mlUrl) {
        HttpClient jdkClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory rf = new JdkClientHttpRequestFactory(jdkClient);
        rf.setReadTimeout(Duration.ofSeconds(15));
        this.http = RestClient.builder().requestFactory(rf).build();
        this.authUrl = authUrl;
        this.userUrl = userUrl;
        this.incidentUrl = incidentUrl;
        this.sosUrl = sosUrl;
        this.routeUrl = routeUrl;
        this.chatbotUrl = chatbotUrl;
        this.notificationUrl = notificationUrl;
        this.mlUrl = mlUrl;
    }

    public Map<String, Object> summary() {
        List<Map<String, Object>> users = fetchList(userUrl + "/api/users");
        List<Map<String, Object>> police = fetchList(userUrl + "/api/users/police");
        List<Map<String, Object>> incidents = fetchList(incidentUrl + "/api/incidents");
        List<Map<String, Object>> sosAlerts = fetchList(sosUrl + "/api/sos");
        List<Map<String, Object>> routes = fetchList(routeUrl + "/api/routes/history");

        List<Map<String, Object>> recent = new ArrayList<>();
        sosAlerts.stream().limit(3).forEach(s -> recent.add(Map.of(
                "type", "SOS_ALERT",
                "description", "SOS from " + s.get("phone") + " at (" + s.get("latitude") + ", " + s.get("longitude") + ")",
                "status", String.valueOf(s.get("status"))
        )));
        incidents.stream().limit(5).forEach(inc -> recent.add(Map.of(
                "type", "INCIDENT",
                "description", inc.get("trackingId") + " — " + inc.get("title"),
                "status", String.valueOf(inc.get("status"))
        )));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("service", "Velora Admin");
        out.put("totalUsers", users.size());
        out.put("totalPolice", police.size());
        out.put("totalIncidents", incidents.size());
        out.put("pendingIncidents", incidents.stream().filter(i -> !CLOSED_INC.contains(str(i, "status"))).count());
        out.put("resolvedIncidents", incidents.stream().filter(i -> RESOLVED_INC.contains(str(i, "status"))).count());
        out.put("totalSos", sosAlerts.size());
        out.put("activeSos", sosAlerts.stream().filter(s -> ACTIVE_SOS.contains(str(s, "status"))).count());
        out.put("routeAnalysesCount", routes.size());
        out.put("recentActivity", recent);
        out.put("servicesHealth", List.of(
                checkHealth("auth-service", authUrl + "/api/auth/health"),
                checkHealth("user-service", userUrl + "/api/users/health"),
                checkHealth("incident-service", incidentUrl + "/api/incidents/health"),
                checkHealth("sos-service", sosUrl + "/api/sos/health"),
                checkHealth("route-service", routeUrl + "/api/routes/health"),
                checkHealth("chatbot-service", chatbotUrl + "/api/chat/health"),
                checkHealth("notification-service", notificationUrl + "/api/notifications/health"),
                Map.of("service", "admin-service", "status", "UP"),
                checkHealth("ml-service", mlUrl + "/health")
        ));
        return out;
    }

    public Map<String, Object> reports() {
        List<Map<String, Object>> incidents = fetchList(incidentUrl + "/api/incidents");
        return Map.of(
                "incidentsByCategory", groupCount(incidents, "category", "OTHER"),
                "incidentsByStatus", groupCount(incidents, "status", "SUBMITTED"),
                "sosByStatus", groupCount(fetchList(sosUrl + "/api/sos"), "status", "NEW"),
                "routesByRiskCategory", groupCount(fetchList(routeUrl + "/api/routes/history"), "riskCategory", "UNKNOWN")
        );
    }

    public Map<String, Object> createPoliceAccount(Map<String, Object> body) {
        return sendPost(userUrl + "/api/users/police", body, "Failed to create police account");
    }

    public List<Map<String, Object>> listPoliceWithWorkload() {
        List<Map<String, Object>> officers = fetchList(userUrl + "/api/users/police");
        List<Map<String, Object>> incidents = fetchList(incidentUrl + "/api/incidents");
        List<Map<String, Object>> sosAlerts = fetchList(sosUrl + "/api/sos");

        return officers.stream().map(off -> {
            String officerId = String.valueOf(off.get("id"));
            long totalInc = incidents.stream().filter(i -> officerId.equals(i.get("assignedOfficerId"))).count();
            long activeCases = incidents.stream().filter(i -> officerId.equals(i.get("assignedOfficerId")) && !CLOSED_INC.contains(str(i, "status"))).count();
            long resolvedCases = incidents.stream().filter(i -> officerId.equals(i.get("assignedOfficerId")) && RESOLVED_INC.contains(str(i, "status"))).count();
            long assignedSos = sosAlerts.stream().filter(s -> officerId.equals(s.get("assignedOfficerId"))).count();

            Map<String, Object> row = new LinkedHashMap<>(off);
            row.put("totalAssignedIncidents", totalInc);
            row.put("activeCases", activeCases);
            row.put("resolvedCases", resolvedCases);
            row.put("assignedSosCount", assignedSos);
            return row;
        }).toList();
    }

    public Map<String, Object> approvePoliceAccount(String officerId, Map<String, String> body) {
        return sendPut(userUrl + "/api/users/police/" + officerId + "/approve",
                body != null ? body : Map.of("accountStatus", "APPROVED"), "Failed to update police approval");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> assignCaseToOfficer(String officerId, Map<String, String> body, String adminPhone) {
        Map<String, Object> officer;
        try {
            officer = http.get().uri(userUrl + "/api/users/police/" + officerId).retrieve().body(Map.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Police officer not found");
        }
        if (officer == null || !"APPROVED".equalsIgnoreCase(str(officer, "accountStatus"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot assign cases to an unapproved or suspended police officer");
        }

        Map<String, String> payload = Map.of(
                "policeOfficerId", String.valueOf(officer.get("id")),
                "officialPoliceId", String.valueOf(officer.get("officialPoliceId")),
                "officerName", String.valueOf(officer.get("fullName")),
                "officerPhone", String.valueOf(officer.getOrDefault("contactNumber", "")),
                "assignedBy", adminPhone != null && !adminPhone.isBlank() ? adminPhone : "ADMIN"
        );

        String incidentId = body.get("incidentId");
        String sosId = body.get("sosId");
        if (incidentId != null && !incidentId.isBlank()) {
            return sendPut(incidentUrl + "/api/incidents/" + incidentId.trim() + "/assign", payload, "Failed to assign incident");
        }
        if (sosId != null && !sosId.isBlank()) {
            return sendPut(sosUrl + "/api/sos/" + sosId.trim() + "/assign", payload, "Failed to assign SOS alert");
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Provide incidentId or sosId to assign");
    }

    public Map<String, Object> policeDashboard(String officerId, String officerPhone) {
        return policeDashboard(officerId, officerPhone, null, null);
    }

    public Map<String, Object> policeDashboard(String officerId, String officerPhone, Double lat, Double lng) {
        if (officerId == null || officerId.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Officer identity missing");
        }
        List<Map<String, Object>> incidents = fetchListWithRole(incidentUrl + "/api/police/incidents", "POLICE", officerId, officerPhone);
        List<Map<String, Object>> sosList = fetchListWithRole(sosUrl + "/api/police/sos", "POLICE", officerId, officerPhone);
        String nearbyUrl = sosUrl + "/api/police/sos/nearby" + (lat != null && lng != null ? "?lat=" + lat + "&lng=" + lng : "");
        List<Map<String, Object>> nearbySos = fetchListWithRole(nearbyUrl, "POLICE", officerId, officerPhone);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalAssignedIncidents", incidents.size());
        out.put("awaitingReview", incidents.stream().filter(i -> Set.of("ASSIGNED", "UNDER_REVIEW", "SUBMITTED").contains(str(i, "status"))).count());
        out.put("activeInvestigations", incidents.stream().filter(i -> Set.of("INVESTIGATION_IN_PROGRESS", "ACTION_TAKEN").contains(str(i, "status"))).count());
        out.put("resolvedIncidents", incidents.stream().filter(i -> RESOLVED_INC.contains(str(i, "status"))).count());
        out.put("authorizedSosAlerts", sosList.size());
        out.put("activeSosAlerts", sosList.stream().filter(s -> ACTIVE_SOS.contains(str(s, "status"))).count());
        out.put("nearbySosCount", nearbySos.size());
        out.put("nearbySosAlerts", nearbySos.stream().limit(8).toList());
        out.put("highPriorityIncidents", incidents.stream().filter(i -> Set.of("HIGH", "CRITICAL").contains(str(i, "severity"))).count());
        out.put("recentCases", incidents.stream().limit(6).toList());
        out.put("recentSos", sosList.stream().limit(5).toList());
        return out;
    }

    public List<Map<String, Object>> listIncidents() { return fetchList(incidentUrl + "/api/incidents"); }
    public Map<String, Object> updateIncidentStatus(String id, Map<String, String> body) { return forwardPatch(incidentUrl + "/api/incidents/" + id + "/status", body); }
    @SuppressWarnings("unchecked")
    public Map<String, Object> markIncidentZone(String id, Map<String, String> body, String adminPhone) {
        try {
            return http.put()
                    .uri(incidentUrl + "/api/incidents/" + id + "/zone")
                    .header("X-Auth-Phone", adminPhone != null ? adminPhone : "ADMIN")
                    .body(body)
                    .retrieve()
                    .body(Map.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to update incident safety zone: " + ex.getMessage());
        }
    }
    public List<Map<String, Object>> listSos() { return fetchList(sosUrl + "/api/sos"); }
    public Map<String, Object> updateSosStatus(String id, Map<String, String> body) { return forwardPatch(sosUrl + "/api/sos/" + id + "/status", body); }
    public List<Map<String, Object>> listUsers() { return fetchList(userUrl + "/api/users"); }
    public Map<String, Object> updateUserRole(String phone, Map<String, String> body) { return forwardPatch(userUrl + "/api/users/" + phone + "/role", body); }
    public Map<String, Object> updateUserStatus(String phone, Map<String, Boolean> body) { return forwardPatch(userUrl + "/api/users/" + phone + "/status", body); }

    private Map<String, Long> groupCount(List<Map<String, Object>> rows, String key, String fallback) {
        Map<String, Long> counts = new LinkedHashMap<>();
        rows.forEach(r -> counts.merge(String.valueOf(r.getOrDefault(key, fallback)), 1L, Long::sum));
        return counts;
    }

    private String str(Map<String, Object> map, String key) {
        return String.valueOf(map.get(key));
    }

    private List<Map<String, Object>> fetchList(String url) {
        try {
            List<Map<String, Object>> res = http.get().uri(url).retrieve().body(new ParameterizedTypeReference<>() {});
            return res != null ? res : List.of();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    private List<Map<String, Object>> fetchListWithRole(String url, String role, String officerId, String phone) {
        try {
            List<Map<String, Object>> res = http.get().uri(url)
                    .header("X-Auth-Role", role)
                    .header("X-Auth-Officer-Id", officerId)
                    .header("X-Auth-Phone", phone != null ? phone : "")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return res != null ? res : List.of();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sendPost(String url, Object body, String errPrefix) {
        try {
            return http.post().uri(url).body(body).retrieve().body(Map.class);
        } catch (HttpClientErrorException ex) {
            throw new ApiException(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getResponseBodyAsString());
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, errPrefix + ": " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sendPut(String url, Object body, String errPrefix) {
        try {
            return http.put().uri(url).body(body).retrieve().body(Map.class);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, errPrefix + ": " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> forwardPatch(String url, Object body) {
        try {
            Map<String, Object> res = http.patch().uri(url).body(body).retrieve().body(Map.class);
            return res != null ? res : Map.of("updated", true);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Downstream update failed: " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> checkHealth(String name, String url) {
        try {
            Map<String, Object> body = http.get().uri(url).retrieve().body(Map.class);
            boolean up = body != null && ("UP".equalsIgnoreCase(str(body, "status")) || "ok".equalsIgnoreCase(str(body, "status")));
            return Map.of("service", name, "status", up ? "UP" : "DEGRADED");
        } catch (Exception ex) {
            return Map.of("service", name, "status", "DOWN");
        }
    }
}
