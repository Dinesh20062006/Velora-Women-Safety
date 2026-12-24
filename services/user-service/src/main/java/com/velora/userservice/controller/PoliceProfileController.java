package com.velora.userservice.controller;

import com.velora.userservice.dto.UpdatePoliceProfileRequest;
import com.velora.userservice.entity.PoliceOfficer;
import com.velora.userservice.exception.ApiException;
import com.velora.userservice.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/police/profile")
public class PoliceProfileController {

    private final UserService userService;

    public PoliceProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public PoliceOfficer getMyProfile(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Phone", required = false) String phone) {
        requirePolice(role);
        return userService.getPoliceProfileByOfficerIdOrPhone(officerId, phone);
    }

    @PutMapping
    public PoliceOfficer updateMyProfile(
            @RequestHeader(value = "X-Auth-Role", required = false) String role,
            @RequestHeader(value = "X-Auth-Officer-Id", required = false) String officerId,
            @RequestHeader(value = "X-Auth-Phone", required = false) String phone,
            @RequestBody UpdatePoliceProfileRequest req) {
        requirePolice(role);
        return userService.updatePermittedPoliceProfile(officerId, phone, req);
    }

    private void requirePolice(String role) {
        if (!"POLICE".equalsIgnoreCase(role)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POLICE role required");
        }
    }
}
