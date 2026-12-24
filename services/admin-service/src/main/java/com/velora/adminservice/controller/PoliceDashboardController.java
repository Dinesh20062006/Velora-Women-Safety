package com.velora.adminservice.controller;

import com.velora.adminservice.exception.ApiException;
import com.velora.adminservice.service.AdminAggregationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/police")
public class PoliceDashboardController {

    private final AdminAggregationService service;

    public PoliceDashboardController(AdminAggregationService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Phone", required = false) String phone,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng) {
        if (!"POLICE".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POLICE role required");
        }
        return service.policeDashboard(officerId, phone, lat, lng);
    }
}
