package com.velora.routeservice.service;

import com.velora.routeservice.dto.AnalyzeRoutesRequest;
import com.velora.routeservice.dto.CandidateRouteDto;
import com.velora.routeservice.entity.RouteAnalysis;
import com.velora.routeservice.repository.RouteAnalysisRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class RouteAnalysisService {

    private static final String ROUTES_FIELD_MASK =
            "routes.description,routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline,routes.legs.startLocation,routes.legs.endLocation";

    private final RouteAnalysisRepository repo;
    private final RestClient mlClient;
    private final RestClient googleRoutesClient;
    private final RestClient googlePlacesClient;
    private final String googleMapsApiKey;

    public RouteAnalysisService(
            RouteAnalysisRepository repo,
            @Value("${velora.ml.url}") String mlUrl,
            @Value("${velora.google.maps-api-key:}") String googleMapsApiKey) {
        this.repo = repo;
        this.mlClient = RestClient.builder().baseUrl(mlUrl).build();
        this.googleRoutesClient = RestClient.builder().baseUrl("https://routes.googleapis.com").build();
        this.googlePlacesClient = RestClient.builder().baseUrl("https://places.googleapis.com").build();
        this.googleMapsApiKey = googleMapsApiKey != null ? googleMapsApiKey.trim() : "";
    }

    public boolean isMlHealthy() {
        try {
            Map<?, ?> res = mlClient.get().uri("/health").retrieve().body(Map.class);
            return res != null && "ok".equalsIgnoreCase(String.valueOf(res.get("status")));
        } catch (Exception ignored) {
            return false;
        }
    }

    public List<RouteAnalysis> history(String phone) {
        if (phone != null && !phone.isBlank()) {
            return repo.findTop30ByUserPhoneOrderByCreatedAtDesc(phone.trim());
        }
        return repo.findTop30ByOrderByCreatedAtDesc();
    }

    public Map<String, Object> previewRoutes(String source, String destination) {
        if (source == null || source.isBlank() || destination == null || destination.isBlank()) {
            return Map.of("routes", List.of(), "googleRoutesActive", false);
        }
        List<CandidateRouteDto> list = googleMapsApiKey.isEmpty()
                ? List.of()
                : fetchGoogleDirectionsAlternatives(source.trim(), destination.trim(), new AnalyzeRoutesRequest());
        return Map.of(
                "source", source.trim(),
                "destination", destination.trim(),
                "googleRoutesActive", !list.isEmpty(),
                "routes", list
        );
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> searchPlaces(String query) {
        if (googleMapsApiKey.isEmpty() || query == null || query.isBlank()) {
            return List.of();
        }
        try {
            Map<String, Object> res = googlePlacesClient.post()
                    .uri("/v1/places:searchText")
                    .header("X-Goog-Api-Key", googleMapsApiKey)
                    .header("X-Goog-FieldMask", "places.displayName,places.formattedAddress,places.location")
                    .body(Map.of("textQuery", query.trim(), "maxResultCount", 5))
                    .retrieve()
                    .body(Map.class);
            List<Map<String, Object>> out = new ArrayList<>();
            if (res != null && res.get("places") instanceof List<?> places) {
                for (Object item : places) {
                    if (item instanceof Map<?, ?> p) {
                        Map<?, ?> loc = p.get("location") instanceof Map<?, ?> m ? m : Map.of();
                        Map<?, ?> dn = p.get("displayName") instanceof Map<?, ?> m ? m : Map.of();
                        Object lat = loc.get("latitude");
                        Object lng = loc.get("longitude");
                        if (lat instanceof Number && lng instanceof Number) {
                            Map<String, Object> row = new LinkedHashMap<>();
                            Object nameVal = dn.get("text");
                            Object addrVal = p.get("formattedAddress");
                            row.put("name", nameVal != null ? String.valueOf(nameVal) : "");
                            row.put("address", addrVal != null ? String.valueOf(addrVal) : "");
                            row.put("lat", ((Number) lat).doubleValue());
                            row.put("lng", ((Number) lng).doubleValue());
                            out.add(row);
                        }
                    }
                }
            }
            return out;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> analyzeAndCompare(AnalyzeRoutesRequest req, String authPhone) {
        List<CandidateRouteDto> candidates = req.getRoutes() != null ? new ArrayList<>(req.getRoutes()) : new ArrayList<>();

        if (candidates.isEmpty() && !googleMapsApiKey.isEmpty()) {
            candidates.addAll(fetchGoogleDirectionsAlternatives(req.getSource(), req.getDestination(), req));
        }

        if (candidates.isEmpty()) {
            CandidateRouteDto defaultRoute = new CandidateRouteDto();
            defaultRoute.setName(req.getSource() + " → " + req.getDestination());
            applyDefaultFeatures(defaultRoute, req, 0);
            candidates.add(defaultRoute);
        }

        List<Map<String, Object>> mlInputList = new ArrayList<>();
        for (CandidateRouteDto c : candidates) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", c.getName());
            m.put("distanceText", c.getDistanceText());
            m.put("durationText", c.getDurationText());
            m.put("lighting", c.getLighting());
            m.put("cctv", c.getCctv());
            m.put("crowd", c.getCrowd());
            m.put("policeProximity", c.getPoliceProximity());
            m.put("emergencyProximity", c.getEmergencyProximity());
            mlInputList.add(m);
        }

        Map<String, Object> mlResponse;
        boolean mlConnected = true;
        try {
            mlResponse = mlClient.post()
                    .uri("/compare")
                    .body(Map.of("routes", mlInputList))
                    .retrieve()
                    .body(Map.class);
            if (mlResponse == null) {
                throw new IllegalStateException("Empty ML response");
            }
        } catch (Exception ex) {
            mlConnected = false;
            mlResponse = computeFallbackComparison(candidates, ex.getMessage());
        }

        String phone = req.getUserPhone() != null && !req.getUserPhone().isBlank()
                ? req.getUserPhone().trim()
                : (authPhone != null ? authPhone.trim() : "");

        Map<String, CandidateRouteDto> byName = new LinkedHashMap<>();
        for (CandidateRouteDto c : candidates) {
            byName.putIfAbsent(c.getName(), c);
        }

        List<String> analysisIds = new ArrayList<>();
        List<Map<String, Object>> enrichedRoutes = new ArrayList<>();
        Object rawRoutes = mlResponse.get("routes");
        if (rawRoutes instanceof List<?> scoredList) {
            for (int i = 0; i < scoredList.size(); i++) {
                if (scoredList.get(i) instanceof Map<?, ?> rawMap) {
                    Map<String, Object> scored = new LinkedHashMap<>((Map<String, Object>) rawMap);
                    String routeName = String.valueOf(scored.get("name"));
                    CandidateRouteDto srcDto = byName.getOrDefault(routeName, i < candidates.size() ? candidates.get(i) : null);

                    RouteAnalysis entity = new RouteAnalysis();
                    entity.setUserPhone(phone);
                    entity.setSource(req.getSource().trim());
                    entity.setDestination(req.getDestination().trim());
                    entity.setRouteName(routeName);
                    entity.setDistanceText(String.valueOf(scored.getOrDefault("distanceText", "Unavailable")));
                    entity.setDurationText(String.valueOf(scored.getOrDefault("durationText", "Unavailable")));
                    if (srcDto != null) {
                        entity.setLighting(srcDto.getLighting());
                        entity.setCctv(srcDto.getCctv());
                        entity.setCrowd(srcDto.getCrowd());
                        entity.setPoliceProximity(srcDto.getPoliceProximity());
                        entity.setEmergencyProximity(srcDto.getEmergencyProximity());
                        scored.put("path", srcDto.getPath() != null ? srcDto.getPath() : List.of());
                        scored.put("startLat", srcDto.getStartLat());
                        scored.put("startLng", srcDto.getStartLng());
                        scored.put("endLat", srcDto.getEndLat());
                        scored.put("endLng", srcDto.getEndLng());
                    }
                    entity.setRiskScore(((Number) scored.get("riskScore")).doubleValue());
                    entity.setRiskCategory(String.valueOf(scored.get("riskCategory")));
                    entity.setRecommended(Boolean.TRUE.equals(scored.get("recommended")));
                    entity.setMlConnected(mlConnected);
                    entity.setExplanation(String.valueOf(scored.get("explanation")));
                    analysisIds.add(repo.save(entity).getId());
                    enrichedRoutes.add(scored);
                }
            }
        }

        Map<String, Object> out = new LinkedHashMap<>(mlResponse);
        out.put("routes", enrichedRoutes);
        out.put("source", req.getSource().trim());
        out.put("destination", req.getDestination().trim());
        out.put("mlConnected", mlConnected);
        out.put("analysisIds", analysisIds);
        return out;
    }

    @SuppressWarnings("unchecked")
    private List<CandidateRouteDto> fetchGoogleDirectionsAlternatives(String source, String destination, AnalyzeRoutesRequest req) {
        List<CandidateRouteDto> list = new ArrayList<>();
        try {
            Map<String, Object> body = Map.of(
                    "origin", Map.of("address", source),
                    "destination", Map.of("address", destination),
                    "travelMode", "DRIVE",
                    "computeAlternativeRoutes", true
            );
            Map<String, Object> res = googleRoutesClient.post()
                    .uri("/directions/v2:computeRoutes")
                    .header("X-Goog-Api-Key", googleMapsApiKey)
                    .header("X-Goog-FieldMask", ROUTES_FIELD_MASK)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (res != null && res.get("routes") instanceof List<?> gRoutes) {
                int idx = 1;
                for (Object item : gRoutes) {
                    if (item instanceof Map<?, ?> rMap) {
                        CandidateRouteDto dto = new CandidateRouteDto();
                        Object desc = rMap.get("description");
                        dto.setName(desc != null && !String.valueOf(desc).isBlank()
                                ? String.valueOf(desc) : "Google Route " + idx);
                        if (rMap.get("distanceMeters") instanceof Number dm) {
                            dto.setDistanceText(formatDistance(dm.doubleValue()));
                        }
                        if (rMap.get("duration") != null) {
                            dto.setDurationText(formatDuration(String.valueOf(rMap.get("duration"))));
                        }
                        if (rMap.get("polyline") instanceof Map<?, ?> poly && poly.get("encodedPolyline") != null) {
                            dto.setPath(decodePolyline(String.valueOf(poly.get("encodedPolyline"))));
                        }
                        if (rMap.get("legs") instanceof List<?> legs && !legs.isEmpty() && legs.get(0) instanceof Map<?, ?> leg) {
                            extractLatLng(leg.get("startLocation"), true, dto);
                            extractLatLng(leg.get("endLocation"), false, dto);
                        }
                        applyDefaultFeatures(dto, req, idx - 1);
                        list.add(dto);
                        idx++;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private void extractLatLng(Object locObj, boolean isStart, CandidateRouteDto dto) {
        if (locObj instanceof Map<?, ?> loc && loc.get("latLng") instanceof Map<?, ?> ll) {
            Object lat = ll.get("latitude");
            Object lng = ll.get("longitude");
            if (lat instanceof Number && lng instanceof Number) {
                if (isStart) {
                    dto.setStartLat(((Number) lat).doubleValue());
                    dto.setStartLng(((Number) lng).doubleValue());
                } else {
                    dto.setEndLat(((Number) lat).doubleValue());
                    dto.setEndLng(((Number) lng).doubleValue());
                }
            }
        }
    }

    private List<double[]> decodePolyline(String encoded) {
        List<double[]> poly = new ArrayList<>();
        int index = 0, len = encoded.length(), lat = 0, lng = 0;
        while (index < len) {
            int b, shift = 0, result = 0;
            do {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
            } while (b >= 0x20 && index < len);
            lat += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));

            shift = 0;
            result = 0;
            while (index < len) {
                b = encoded.charAt(index++) - 63;
                result |= (b & 0x1f) << shift;
                shift += 5;
                if (b < 0x20) break;
            }
            lng += ((result & 1) != 0 ? ~(result >> 1) : (result >> 1));
            poly.add(new double[]{lat / 1E5, lng / 1E5});
        }
        return poly;
    }

    private void applyDefaultFeatures(CandidateRouteDto dto, AnalyzeRoutesRequest req, int routeIndex) {
        if (dto.getLighting() == null && req.getLighting() != null) {
            dto.setLighting(routeIndex == 0 ? req.getLighting() : Math.max(0.1, Math.round((req.getLighting() - 0.15 * routeIndex) * 100.0) / 100.0));
        }
        if (dto.getCctv() == null && req.getCctv() != null) {
            dto.setCctv(routeIndex == 0 ? req.getCctv() : Math.max(0.1, Math.round((req.getCctv() - 0.15 * routeIndex) * 100.0) / 100.0));
        }
        if (dto.getCrowd() == null && req.getCrowd() != null) dto.setCrowd(req.getCrowd());
        if (dto.getPoliceProximity() == null && req.getPoliceProximity() != null) dto.setPoliceProximity(req.getPoliceProximity());
        if (dto.getEmergencyProximity() == null && req.getEmergencyProximity() != null) dto.setEmergencyProximity(req.getEmergencyProximity());
    }

    private String formatDistance(double meters) {
        return meters >= 1000
                ? String.format(Locale.US, "%.1f km", meters / 1000.0)
                : Math.round(meters) + " m";
    }

    private String formatDuration(String isoSeconds) {
        try {
            long totalSec = Long.parseLong(isoSeconds.replace("s", "").trim());
            long mins = Math.max(1, Math.round(totalSec / 60.0));
            return mins >= 60 ? (mins / 60) + " hr " + (mins % 60) + " mins" : mins + " mins";
        } catch (Exception ex) {
            return isoSeconds;
        }
    }

    private Map<String, Object> computeFallbackComparison(List<CandidateRouteDto> candidates, String reason) {
        List<Map<String, Object>> scored = new ArrayList<>();
        for (CandidateRouteDto c : candidates) {
            List<String> unavailable = new ArrayList<>();
            double l = c.getLighting() != null ? c.getLighting() : markUnavailable(unavailable, "lighting");
            double cc = c.getCctv() != null ? c.getCctv() : markUnavailable(unavailable, "cctv");
            double cr = c.getCrowd() != null ? c.getCrowd() : markUnavailable(unavailable, "crowd");
            double p = c.getPoliceProximity() != null ? c.getPoliceProximity() : markUnavailable(unavailable, "policeProximity");
            double e = c.getEmergencyProximity() != null ? c.getEmergencyProximity() : markUnavailable(unavailable, "emergencyProximity");

            double raw = (1 - l) * 30 + (1 - cc) * 22 + (1 - cr) * 14 + (1 - p) * 20 + (1 - e) * 14;
            double score = Math.round(Math.max(0, Math.min(100, raw)) * 10.0) / 10.0;
            String cat = score < 35 ? "LOW RISK" : score < 65 ? "MEDIUM RISK" : "HIGH RISK";

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", c.getName());
            item.put("distanceText", c.getDistanceText());
            item.put("durationText", c.getDurationText());
            item.put("riskScore", score);
            item.put("riskCategory", cat);
            item.put("unavailableFeatures", unavailable);
            item.put("explanation", "ML service unreachable (" + reason + "); fallback illustrative score computed.");
            scored.add(item);
        }
        scored.sort(Comparator.comparingDouble(r -> ((Number) r.get("riskScore")).doubleValue()));
        for (int i = 0; i < scored.size(); i++) {
            scored.get(i).put("recommended", i == 0);
        }
        return Map.of(
                "recommendedRoute", scored.get(0).get("name"),
                "lowestRiskScore", scored.get(0).get("riskScore"),
                "modelMode", "FALLBACK_DEMO",
                "modelNotice", "Illustrative fallback score; ML service unreachable. Not a guarantee of safety.",
                "routes", scored
        );
    }

    private double markUnavailable(List<String> unavailable, String name) {
        unavailable.add(name);
        return 0.5;
    }
}
