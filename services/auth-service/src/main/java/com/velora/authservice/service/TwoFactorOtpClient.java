package com.velora.authservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class TwoFactorOtpClient {

    private final String apiKey;
    private final RestClient restClient;

    public TwoFactorOtpClient(
            @Value("${velora.sms.twofactor-api-key:}") String apiKey,
            @Value("${velora.sms.twofactor-base-url:https://2factor.in/API/V1}") String baseUrl) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        String normalizedBase = baseUrl == null || baseUrl.isBlank()
                ? "https://2factor.in/API/V1"
                : baseUrl.trim();
        this.restClient = RestClient.builder().baseUrl(normalizedBase).build();
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    public String activeProviderMode() {
        return isConfigured() ? "TWOFACTOR_SMS" : "DEV_RANDOM_OTP";
    }

    /**
     * Triggers 2Factor.in AUTOGEN SMS OTP delivery using 2Factor's default approved OTP template
     * and returns the verification Session ID from Details.
     */
    @SuppressWarnings("unchecked")
    public String sendAutogen(String phone) {
        String target = phone.startsWith("+") ? phone.substring(1) : phone;
        Map<String, Object> res = restClient.get()
                .uri("/{apiKey}/SMS/{phone}/AUTOGEN", apiKey, target)
                .retrieve()
                .body(Map.class);
        if (res == null || !"Success".equalsIgnoreCase(String.valueOf(res.get("Status")))) {
            throw new IllegalStateException("2Factor AUTOGEN failed: " + (res != null ? res.get("Details") : "empty response"));
        }
        String sessionId = String.valueOf(res.getOrDefault("Details", "")).trim();
        if (sessionId.isEmpty()) {
            throw new IllegalStateException("2Factor AUTOGEN returned empty session ID");
        }
        return sessionId;
    }

    /**
     * Verifies a user-entered OTP against 2Factor.in using the session ID returned by AUTOGEN.
     * Returns false on OTP mismatch or expiry (4xx), throws on transport/5xx errors.
     */
    @SuppressWarnings("unchecked")
    public boolean verifyOtp(String sessionId, String otp) {
        try {
            Map<String, Object> res = restClient.get()
                    .uri("/{apiKey}/SMS/VERIFY/{sessionId}/{otp}", apiKey, sessionId, otp)
                    .retrieve()
                    .body(Map.class);
            return res != null
                    && "Success".equalsIgnoreCase(String.valueOf(res.get("Status")))
                    && String.valueOf(res.getOrDefault("Details", "")).toLowerCase().contains("matched");
        } catch (HttpClientErrorException ex) {
            return false;
        }
    }
}
