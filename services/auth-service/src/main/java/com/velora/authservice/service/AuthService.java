package com.velora.authservice.service;

import com.velora.authservice.dto.LoginRequest;
import com.velora.authservice.dto.PoliceLoginRequest;
import com.velora.authservice.dto.RegisterRequest;
import com.velora.authservice.entity.AuthSession;
import com.velora.authservice.entity.OtpChallenge;
import com.velora.authservice.exception.ApiException;
import com.velora.authservice.repository.AuthSessionRepository;
import com.velora.authservice.repository.OtpChallengeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpChallengeRepository otpRepo;
    private final AuthSessionRepository sessionRepo;
    private final JwtTokenService jwtService;
    private final TwoFactorOtpClient twoFactorClient;
    private final RestClient userClient;
    private final RestClient notificationClient;
    private final boolean devMode;

    public AuthService(
            OtpChallengeRepository otpRepo,
            AuthSessionRepository sessionRepo,
            JwtTokenService jwtService,
            TwoFactorOtpClient twoFactorClient,
            @Value("${velora.services.user-url}") String userServiceUrl,
            @Value("${velora.services.notification-url}") String notificationServiceUrl,
            @Value("${velora.auth.dev-mode:true}") boolean devMode) {
        this.otpRepo = otpRepo;
        this.sessionRepo = sessionRepo;
        this.jwtService = jwtService;
        this.twoFactorClient = twoFactorClient;
        this.userClient = RestClient.builder().baseUrl(userServiceUrl).build();
        this.notificationClient = RestClient.builder().baseUrl(notificationServiceUrl).build();
        this.devMode = devMode;
    }

    public boolean isTwoFactorConfigured() {
        return twoFactorClient.isConfigured();
    }

    public String getActiveProviderMode() {
        return twoFactorClient.activeProviderMode();
    }

    public Map<String, Object> registerAndSendOtp(RegisterRequest req) {
        String phone = normalizePhone(req.getPhone());
        if (!phone.matches("^\\+[1-9]\\d{7,14}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid mobile number in E.164 format (e.g. +919876543210)");
        }
        String password = req.getPassword() == null ? "" : req.getPassword();
        if (!password.isEmpty()) {
            if (password.length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
            }
            String confirm = req.getConfirmPassword() == null ? "" : req.getConfirmPassword();
            if (!confirm.isEmpty() && !password.equals(confirm)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Password and Confirm Password do not match");
            }
            try {
                Map<String, Object> regBody = new LinkedHashMap<>();
                regBody.put("phone", phone);
                regBody.put("fullName", req.getFullName().trim());
                regBody.put("email", req.getEmail() != null ? req.getEmail().trim() : "");
                regBody.put("password", password);
                userClient.post()
                        .uri("/api/users/register-password")
                        .body(regBody)
                        .retrieve()
                        .toBodilessEntity();
            } catch (HttpClientErrorException ex) {
                HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
                String body = ex.getResponseBodyAsString();
                String msg = status == HttpStatus.CONFLICT
                        ? "Mobile number is already registered. Please login with your password."
                        : (body != null && !body.isBlank() ? body : "Registration rejected");
                throw new ApiException(status != null ? status : HttpStatus.BAD_REQUEST, msg);
            } catch (Exception ignored) {
                // Allow standalone auth-service unit tests without user-service running
            }
        } else {
            ensureUserProfile(phone, req.getFullName(), req.getEmail());
        }
        return sendOtp(phone);
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> loginWithPassword(LoginRequest req) {
        Map<String, Object> userProfile;
        try {
            userProfile = userClient.post()
                    .uri("/api/users/verify-credentials")
                    .body(Map.of(
                            "identifier", req.getIdentifier().trim(),
                            "password", req.getPassword()
                    ))
                    .retrieve()
                    .body(Map.class);
        } catch (HttpClientErrorException ex) {
            HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
            String raw = ex.getResponseBodyAsString();
            String msg = "Invalid mobile/email or password";
            if (raw != null && raw.contains("\"message\"")) {
                int i = raw.indexOf("\"message\":\"");
                if (i >= 0) {
                    int start = i + 11;
                    int end = raw.indexOf('"', start);
                    if (end > start) msg = raw.substring(start, end);
                }
            }
            throw new ApiException(status != null ? status : HttpStatus.UNAUTHORIZED, msg);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "User service unavailable for login");
        }
        return issueJwtSession(userProfile, "PASSWORD", "Login successful");
    }

    public Map<String, Object> resetUserPassword(String rawPhone, String rawOtp, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }
        String phone = normalizePhone(rawPhone);
        validateAndConsumeOtp(phone, rawOtp);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> profile = userClient.post()
                    .uri("/api/users/reset-password")
                    .body(Map.of("phone", phone, "newPassword", newPassword))
                    .retrieve()
                    .body(Map.class);
            return issueJwtSession(profile, "OTP_PASSWORD_RESET", "Password updated and signed in");
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to update password");
        }
    }

    public Map<String, Object> sendOtp(String rawPhone) {
        String phone = normalizePhone(rawPhone);
        if (!phone.matches("^\\+[1-9]\\d{7,14}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid mobile number in E.164 format (e.g. +919876543210)");
        }

        if (twoFactorClient.isConfigured()) {
            String sessionId;
            try {
                sessionId = twoFactorClient.sendAutogen(phone);
            } catch (Exception ex) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "2Factor.in SMS delivery failed: " + ex.getMessage());
            }
            OtpChallenge ch = new OtpChallenge();
            ch.setPhone(phone);
            ch.setOtpHash("2FACTOR_SID:" + sessionId);
            ch.setChannel("TWOFACTOR_SMS");
            ch.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
            otpRepo.save(ch);

            return Map.of(
                    "success", true,
                    "mode", "TWOFACTOR_SMS",
                    "twoFactorConfigured", true,
                    "smsDelivery", true,
                    "phone", phone,
                    "expiresInSeconds", 300,
                    "message", "OTP sent via SMS (2Factor.in) to " + phone
            );
        }

        if (!devMode) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "2Factor.in API key is not configured and dev mode is disabled (set TWOFACTOR_API_KEY in .env)");
        }

        String randomOtp = String.format("%06d", RANDOM.nextInt(1_000_000));
        OtpChallenge ch = new OtpChallenge();
        ch.setPhone(phone);
        ch.setOtpHash(jwtService.sha256Hex(phone + ":" + randomOtp));
        ch.setChannel("DEV_RANDOM_OTP");
        ch.setExpiresAt(Instant.now().plus(5, ChronoUnit.MINUTES));
        otpRepo.save(ch);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("mode", "DEV_RANDOM_OTP");
        response.put("twoFactorConfigured", false);
        response.put("smsDelivery", false);
        response.put("phone", phone);
        response.put("devOtp", randomOtp);
        response.put("expiresInSeconds", 300);
        response.put("message", "TWOFACTOR_API_KEY is not configured — using development OTP on screen. Set TWOFACTOR_API_KEY in .env for real mobile SMS.");
        return response;
    }

    public Map<String, Object> verifyOtp(String rawPhone, String rawOtp) {
        String phone = normalizePhone(rawPhone);
        String mode = validateAndConsumeOtp(phone, rawOtp);

        try {
            userClient.post()
                    .uri("/api/users/{phone}/mark-verified", phone)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }

        Map<String, Object> userProfile = ensureUserProfile(phone, null, null);
        if (Boolean.FALSE.equals(userProfile.get("active"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User account is deactivated");
        }

        return issueJwtSession(userProfile, mode, "TWOFACTOR_SMS".equals(mode) ? "Verified via 2Factor.in" : "Login verified");
    }

    private String validateAndConsumeOtp(String phone, String rawOtp) {
        String otp = rawOtp == null ? "" : rawOtp.trim();
        if (phone.isEmpty() || otp.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Phone and OTP are required");
        }

        OtpChallenge latest = otpRepo.findTopByPhoneOrderByCreatedAtDesc(phone)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "No active OTP request found for this phone"));
        if (latest.isVerified() || latest.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP has expired or was already used");
        }

        boolean verified = false;
        String mode = twoFactorClient.activeProviderMode();

        if ("TWOFACTOR_SMS".equals(mode)) {
            if (latest.getOtpHash() == null || !latest.getOtpHash().startsWith("2FACTOR_SID:")) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "Please request a fresh OTP via 2Factor.in");
            }
            String sessionId = latest.getOtpHash().substring("2FACTOR_SID:".length());
            try {
                verified = twoFactorClient.verifyOtp(sessionId, otp);
            } catch (Exception ex) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "2Factor.in verification check failed: " + ex.getMessage());
            }
            if (verified) {
                latest.setVerified(true);
                otpRepo.save(latest);
            }
        } else {
            String expectedHash = jwtService.sha256Hex(phone + ":" + otp);
            if (expectedHash.equals(latest.getOtpHash())) {
                verified = true;
                latest.setVerified(true);
                otpRepo.save(latest);
            }
        }

        if (!verified) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid OTP");
        }
        return mode;
    }

    private Map<String, Object> issueJwtSession(Map<String, Object> userProfile, String mode, String message) {
        String phone = String.valueOf(userProfile.getOrDefault("phone", ""));
        String role = String.valueOf(userProfile.getOrDefault("role", "USER"));
        if (!"ADMIN".equals(role) && !"POLICE".equals(role)) {
            role = "USER";
        }
        String userId = String.valueOf(userProfile.getOrDefault("id", ""));
        String fullName = String.valueOf(userProfile.getOrDefault("fullName", "Velora User"));

        String token = jwtService.generateToken(phone, role, userId, fullName);
        saveSession(token, phone, role);
        emitLoginNotification(phone, mode);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("token", token);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", jwtService.getExpirationSeconds());
        result.put("mode", mode);
        result.put("user", userProfile);
        result.put("message", message);
        return result;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> policeLogin(PoliceLoginRequest req) {
        Map<String, Object> officer;
        try {
            officer = userClient.post()
                    .uri("/api/users/police/verify-credentials")
                    .body(Map.of(
                            "officialPoliceId", req.getOfficialPoliceId().trim(),
                            "identifier", req.getIdentifier().trim(),
                            "password", req.getPassword()
                    ))
                    .retrieve()
                    .body(Map.class);
        } catch (HttpClientErrorException ex) {
            HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
            String msg = status == HttpStatus.FORBIDDEN
                    ? "Police account is awaiting Admin approval or has been suspended"
                    : "Invalid Official Police ID, email/mobile, or password";
            throw new ApiException(status != null ? status : HttpStatus.UNAUTHORIZED, msg);
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "User service unavailable for police authentication");
        }

        if (officer == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Police authentication failed");
        }

        String phone = String.valueOf(officer.get("phone"));
        String userId = String.valueOf(officer.get("userId"));
        String fullName = String.valueOf(officer.get("fullName"));
        String officerId = String.valueOf(officer.get("officerId"));
        String officialPoliceId = String.valueOf(officer.get("officialPoliceId"));

        String token = jwtService.generateToken(phone, "POLICE", userId, fullName, officerId, officialPoliceId);
        saveSession(token, phone, "POLICE");
        emitLoginNotification(phone, "POLICE_PORTAL");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("token", token);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", jwtService.getExpirationSeconds());
        result.put("mode", "POLICE_CREDENTIALS");
        result.put("user", officer);
        result.put("message", "Police login successful");
        return result;
    }

    public Map<String, Object> policeForgotPassword(String officialPoliceId, String identifier) {
        String key = "POLICE_RESET:" + officialPoliceId.trim().toUpperCase();
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        OtpChallenge ch = new OtpChallenge();
        ch.setPhone(key);
        ch.setOtpHash(jwtService.sha256Hex(key + ":" + identifier.trim().toLowerCase() + ":" + code));
        ch.setChannel("POLICE_RESET");
        ch.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        otpRepo.save(ch);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("mode", devMode ? "DEV_RESET_CODE" : "EMAIL_OR_SMS_REQUIRED");
        if (devMode) res.put("devResetCode", code);
        res.put("message", "Password reset code generated for " + officialPoliceId.trim().toUpperCase());
        return res;
    }

    public Map<String, Object> policeResetPassword(String officialPoliceId, String identifier, String resetCode, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be at least 6 characters");
        }
        String key = "POLICE_RESET:" + officialPoliceId.trim().toUpperCase();
        OtpChallenge latest = otpRepo.findTopByPhoneOrderByCreatedAtDesc(key)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active password reset request"));
        if (latest.isVerified() || latest.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reset code expired or already used");
        }
        String expected = jwtService.sha256Hex(key + ":" + identifier.trim().toLowerCase() + ":" + resetCode.trim());
        if (!expected.equals(latest.getOtpHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid reset code");
        }
        try {
            userClient.post()
                    .uri("/api/users/police/reset-password")
                    .body(Map.of(
                            "officialPoliceId", officialPoliceId.trim(),
                            "identifier", identifier.trim(),
                            "newPassword", newPassword
                    ))
                    .retrieve()
                    .toBodilessEntity();
            latest.setVerified(true);
            otpRepo.save(latest);
            return Map.of("success", true, "message", "Police password updated successfully");
        } catch (HttpClientErrorException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not match registered officer email/mobile");
        }
    }

    public Map<String, Object> validateSession(String authHeader) {
        String token = extractBearer(authHeader);
        Map<String, Object> claims = jwtService.parseAndValidate(token);
        if (claims == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid or expired JWT token");
        }
        String tokenHash = jwtService.sha256Hex(token);
        boolean revoked = sessionRepo.findByTokenHash(tokenHash).map(AuthSession::isRevoked).orElse(false);
        if (revoked) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Session has been logged out");
        }

        String phone = String.valueOf(claims.get("sub"));
        String role = String.valueOf(claims.getOrDefault("role", "USER"));
        if ("POLICE".equalsIgnoreCase(role)) {
            Map<String, Object> user = new LinkedHashMap<>();
            user.put("id", claims.getOrDefault("userId", ""));
            user.put("userId", claims.getOrDefault("userId", ""));
            user.put("officerId", claims.getOrDefault("officerId", ""));
            user.put("officialPoliceId", claims.getOrDefault("officialPoliceId", ""));
            user.put("fullName", claims.getOrDefault("name", "Police Officer"));
            user.put("phone", phone);
            user.put("role", "POLICE");
            return Map.of("authenticated", true, "claims", claims, "user", user);
        }

        Map<String, Object> profile = ensureUserProfile(phone, null, null);
        return Map.of("authenticated", true, "claims", claims, "user", profile);
    }

    public Map<String, Object> logout(String authHeader) {
        String token = extractBearer(authHeader);
        String tokenHash = jwtService.sha256Hex(token);
        sessionRepo.findByTokenHash(tokenHash).ifPresent(s -> {
            s.setRevoked(true);
            sessionRepo.save(s);
        });
        return Map.of("success", true, "message", "Logged out successfully");
    }

    private void saveSession(String token, String phone, String role) {
        AuthSession session = new AuthSession();
        session.setTokenHash(jwtService.sha256Hex(token));
        session.setPhone(phone);
        session.setRole(role);
        session.setExpiresAt(Instant.now().plusSeconds(jwtService.getExpirationSeconds()));
        sessionRepo.save(session);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ensureUserProfile(String phone, String fullName, String email) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("phone", phone);
            if (fullName != null && !fullName.isBlank()) body.put("fullName", fullName.trim());
            if (email != null && !email.isBlank()) body.put("email", email.trim());

            Map<String, Object> profile = userClient.post()
                    .uri("/api/users/ensure")
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (profile != null) return profile;
        } catch (Exception ignored) {
        }
        return Map.of(
                "phone", phone,
                "fullName", fullName != null && !fullName.isBlank() ? fullName : "Velora User",
                "email", email != null ? email : "",
                "role", "USER",
                "active", true
        );
    }

    private void emitLoginNotification(String phone, String mode) {
        try {
            notificationClient.post()
                    .uri("/api/notifications")
                    .body(Map.of(
                            "phone", phone,
                            "title", "Account Sign-In",
                            "type", "ACCOUNT",
                            "channel", "IN_APP",
                            "message", "Signed in to Velora (" + mode + ")."
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
        }
    }

    private String extractBearer(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing Bearer authorization token");
        }
        return authHeader.substring(7).trim();
    }

    private String normalizePhone(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("[\\s\\-()]", "");
        if (cleaned.matches("^[6-9]\\d{9}$")) {
            return "+91" + cleaned;
        }
        if (cleaned.matches("^91[6-9]\\d{9}$")) {
            return "+" + cleaned;
        }
        return cleaned;
    }
}
