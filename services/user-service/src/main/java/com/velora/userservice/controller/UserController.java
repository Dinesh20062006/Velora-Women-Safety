package com.velora.userservice.controller;

import com.velora.userservice.dto.*;
import com.velora.userservice.entity.EmergencyContact;
import com.velora.userservice.entity.PoliceOfficer;
import com.velora.userservice.entity.UserProfile;
import com.velora.userservice.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "user-service");
    }

    @GetMapping
    public List<UserProfile> listAll() {
        return userService.listAllUsers();
    }

    @PostMapping("/ensure")
    public UserProfile ensure(@RequestBody EnsureUserRequest req) {
        return userService.ensureUser(req);
    }

    @PostMapping("/register-password")
    public UserProfile registerWithPassword(@RequestBody EnsureUserRequest req) {
        return userService.registerWithPassword(req);
    }

    @PostMapping("/{phone}/mark-verified")
    public UserProfile markVerified(@PathVariable String phone) {
        return userService.markPhoneVerified(phone);
    }

    @PostMapping("/verify-credentials")
    public UserProfile verifyUserCredentials(@RequestBody Map<String, String> body) {
        return userService.verifyUserCredentials(
                body.getOrDefault("identifier", ""),
                body.getOrDefault("password", "")
        );
    }

    @PostMapping("/reset-password")
    public UserProfile resetUserPassword(@RequestBody Map<String, String> body) {
        return userService.resetUserPassword(
                body.getOrDefault("phone", ""),
                body.getOrDefault("newPassword", "")
        );
    }

    @GetMapping("/{phone}")
    public Map<String, Object> get(@PathVariable String phone) {
        return userService.getProfileWithContacts(phone);
    }

    @PutMapping("/{phone}")
    public UserProfile update(@PathVariable String phone, @RequestBody UpdateProfileRequest req) {
        return userService.updateProfile(phone, req);
    }

    @PatchMapping("/{phone}/role")
    public UserProfile updateRole(@PathVariable String phone, @RequestBody Map<String, String> body) {
        return userService.updateRole(phone, body.getOrDefault("role", ""));
    }

    @PatchMapping("/{phone}/status")
    public UserProfile updateStatus(@PathVariable String phone, @RequestBody Map<String, Boolean> body) {
        return userService.updateStatus(phone, Boolean.TRUE.equals(body.get("active")));
    }

    @GetMapping("/{phone}/contacts")
    public List<EmergencyContact> listContacts(@PathVariable String phone) {
        return userService.listContacts(phone);
    }

    @PostMapping("/{phone}/contacts")
    public EmergencyContact addContact(@PathVariable String phone, @Valid @RequestBody ContactRequest req) {
        return userService.addContact(phone, req);
    }

    @PutMapping("/{phone}/contacts/{contactId}")
    public EmergencyContact updateContact(
            @PathVariable String phone,
            @PathVariable String contactId,
            @Valid @RequestBody ContactRequest req) {
        return userService.updateContact(phone, contactId, req);
    }

    @DeleteMapping("/{phone}/contacts/{contactId}")
    public Map<String, Object> deleteContact(@PathVariable String phone, @PathVariable String contactId) {
        userService.deleteContact(phone, contactId);
        return Map.of("deleted", true, "id", contactId);
    }

    // ---- Police Accounts (Admin & Internal Auth) ----

    @PostMapping("/police")
    public ResponseEntity<PoliceOfficer> createPolice(@Valid @RequestBody CreatePoliceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createPoliceOfficer(req));
    }

    @GetMapping("/police")
    public List<PoliceOfficer> listPolice() {
        return userService.listPoliceOfficers();
    }

    @GetMapping("/police/{id}")
    public PoliceOfficer getPolice(@PathVariable String id) {
        return userService.getPoliceOfficerById(id);
    }

    @PutMapping("/police/{id}/approve")
    public PoliceOfficer approvePolice(@PathVariable String id, @RequestBody(required = false) Map<String, String> body) {
        String status = body != null ? body.getOrDefault("accountStatus", "APPROVED") : "APPROVED";
        return userService.approveOrUpdatePoliceStatus(id, status);
    }

    @PostMapping("/police/verify-credentials")
    public Map<String, Object> verifyPoliceCredentials(@RequestBody Map<String, String> body) {
        return userService.verifyPoliceCredentials(
                body.getOrDefault("officialPoliceId", ""),
                body.getOrDefault("identifier", ""),
                body.getOrDefault("password", "")
        );
    }

    @PostMapping("/police/reset-password")
    public Map<String, Object> resetPolicePassword(@RequestBody Map<String, String> body) {
        userService.resetPolicePassword(
                body.getOrDefault("officialPoliceId", ""),
                body.getOrDefault("identifier", ""),
                body.getOrDefault("newPassword", "")
        );
        return Map.of("success", true, "message", "Password updated");
    }
}
