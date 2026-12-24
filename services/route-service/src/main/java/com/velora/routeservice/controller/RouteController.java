package com.velora.routeservice.controller;

import com.velora.routeservice.dto.AnalyzeRoutesRequest;
import com.velora.routeservice.entity.RouteAnalysis;
import com.velora.routeservice.service.RouteAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteAnalysisService service;

    public RouteController(RouteAnalysisService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "route-service",
                "mlConnected", service.isMlHealthy()
        );
    }

    @GetMapping("/preview")
    public Map<String, Object> preview(@RequestParam String source, @RequestParam String destination) {
        return service.previewRoutes(source, destination);
    }

    @GetMapping("/places")
    public List<Map<String, Object>> places(@RequestParam String q) {
        return service.searchPlaces(q);
    }

    @GetMapping("/history")
    public List<RouteAnalysis> history(@RequestParam(required = false) String phone) {
        return service.history(phone);
    }

    @PostMapping("/analyze")
    public Map<String, Object> analyze(
            @Valid @RequestBody AnalyzeRoutesRequest req,
            @RequestHeader(value = "X-Auth-Phone", required = false) String authPhone) {
        return service.analyzeAndCompare(req, authPhone);
    }
}
