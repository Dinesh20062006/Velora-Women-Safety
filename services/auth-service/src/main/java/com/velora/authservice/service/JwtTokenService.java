package com.velora.authservice.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class JwtTokenService {

    private static final Base64.Encoder B64_URL = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DECODER = Base64.getUrlDecoder();
    private static final Set<String> ALLOWED_ROLES = Set.of("USER", "ADMIN", "POLICE");

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long expirationSeconds;

    public JwtTokenService(
            ObjectMapper objectMapper,
            @Value("${velora.jwt.secret}") String secret,
            @Value("${velora.jwt.expiration-seconds:86400}") long expirationSeconds) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = expirationSeconds;
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public String generateToken(String phone, String role, String userId, String fullName) {
        return generateToken(phone, role, userId, fullName, null, null);
    }

    public String generateToken(String phone, String role, String userId, String fullName, String officerId, String officialPoliceId) {
        try {
            long now = Instant.now().getEpochSecond();
            String normRole = role != null && ALLOWED_ROLES.contains(role.toUpperCase()) ? role.toUpperCase() : "USER";
            Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", phone);
            payload.put("role", normRole);
            payload.put("userId", userId != null ? userId : "");
            payload.put("name", fullName != null ? fullName : "Velora User");
            if (officerId != null && !officerId.isBlank()) {
                payload.put("officerId", officerId);
            }
            if (officialPoliceId != null && !officialPoliceId.isBlank()) {
                payload.put("officialPoliceId", officialPoliceId);
            }
            payload.put("jti", UUID.randomUUID().toString());
            payload.put("iat", now);
            payload.put("exp", now + expirationSeconds);

            String headerPart = B64_URL.encodeToString(objectMapper.writeValueAsBytes(header));
            String payloadPart = B64_URL.encodeToString(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerPart + "." + payloadPart;
            return signingInput + "." + sign(signingInput);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT token", e);
        }
    }

    public Map<String, Object> parseAndValidate(String token) {
        try {
            if (token == null || token.isBlank()) return null;
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            Map<String, Object> claims = objectMapper.readValue(B64_DECODER.decode(parts[1]), new TypeReference<>() {});
            if (claims.get("exp") instanceof Number expNum && Instant.now().getEpochSecond() >= expNum.longValue()) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            return null;
        }
    }

    public String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private String sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return B64_URL.encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
