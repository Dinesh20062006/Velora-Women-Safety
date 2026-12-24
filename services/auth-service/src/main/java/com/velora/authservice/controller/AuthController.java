package com.velora.authservice.controller;

import com.velora.authservice.dto.LoginRequest;
import com.velora.authservice.dto.PoliceLoginRequest;
import com.velora.authservice.dto.RegisterRequest;
import com.velora.authservice.dto.SendOtpRequest;
import com.velora.authservice.dto.VerifyOtpRequest;
import com.velora.authservice.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "auth-service",
                "twoFactorConfigured", authService.isTwoFactorConfigured(),
                "mode", authService.getActiveProviderMode()
        );
    }

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest req) {
        return authService.registerAndSendOtp(req);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest req) {
        return authService.loginWithPassword(req);
    }

    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(@Valid @RequestBody SendOtpRequest req) {
        return authService.sendOtp(req.getPhone());
    }

    @PostMapping("/reset-password")
    public Map<String, Object> resetPassword(@RequestBody Map<String, String> body) {
        return authService.resetUserPassword(
                body.getOrDefault("phone", ""),
                body.getOrDefault("otp", ""),
                body.getOrDefault("newPassword", "")
        );
    }

    @PostMapping("/send-otp")
    public Map<String, Object> sendOtp(@Valid @RequestBody SendOtpRequest req) {
        return authService.sendOtp(req.getPhone());
    }

    @PostMapping("/verify-otp")
    public Map<String, Object> verifyOtp(@Valid @RequestBody VerifyOtpRequest req) {
        return authService.verifyOtp(req.getPhone(), req.getOtp());
    }

    @PostMapping("/police/login")
    public Map<String, Object> policeLogin(@Valid @RequestBody PoliceLoginRequest req) {
        return authService.policeLogin(req);
    }

    @PostMapping("/police/forgot-password")
    public Map<String, Object> policeForgotPassword(@RequestBody Map<String, String> body) {
        return authService.policeForgotPassword(
                body.getOrDefault("officialPoliceId", ""),
                body.getOrDefault("identifier", "")
        );
    }

    @PostMapping("/police/reset-password")
    public Map<String, Object> policeResetPassword(@RequestBody Map<String, String> body) {
        return authService.policeResetPassword(
                body.getOrDefault("officialPoliceId", ""),
                body.getOrDefault("identifier", ""),
                body.getOrDefault("resetCode", ""),
                body.getOrDefault("newPassword", "")
        );
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return authService.logout(authHeader);
    }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        return authService.validateSession(authHeader);
    }
}
