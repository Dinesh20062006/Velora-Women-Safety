package com.velora.gateway.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Set;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {

    private static final Base64.Encoder B64_URL = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder B64_DECODER = Base64.getUrlDecoder();
    private static final Set<String> VALID_ROLES = Set.of("USER", "ADMIN", "POLICE");

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final boolean enforceAdminAuth;

    public JwtGatewayFilter(
            ObjectMapper objectMapper,
            @Value("${velora.jwt.secret}") String secret,
            @Value("${velora.gateway.enforce-admin-auth:true}") boolean enforceAdminAuth) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.enforceAdminAuth = enforceAdminAuth;
    }

    @Override
    public int getOrder() {
        return -10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getURI().getPath();
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        Map<String, Object> claims = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            claims = parseAndValidate(authHeader.substring(7).trim());
        }

        if (enforceAdminAuth && path.startsWith("/api/admin") && !path.equals("/api/admin/health")) {
            if (claims == null) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Authentication required for admin operations");
            }
            String role = String.valueOf(claims.getOrDefault("role", "USER")).toUpperCase();
            if (!"ADMIN".equals(role)) {
                return reject(exchange, HttpStatus.FORBIDDEN, "ADMIN role required");
            }
        }

        if (path.startsWith("/api/police")) {
            if (claims == null) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Police authentication required");
            }
            String role = String.valueOf(claims.getOrDefault("role", "USER")).toUpperCase();
            if (!"POLICE".equals(role)) {
                return reject(exchange, HttpStatus.FORBIDDEN, "POLICE role required");
            }
        }

        if (path.startsWith("/api/incidents/attachments")) {
            if (claims == null) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "Authentication required to access attachments");
            }
        }

        if (claims != null) {
            String phone = String.valueOf(claims.getOrDefault("sub", ""));
            String rawRole = String.valueOf(claims.getOrDefault("role", "USER")).toUpperCase();
            String role = VALID_ROLES.contains(rawRole) ? rawRole : "USER";
            String userId = String.valueOf(claims.getOrDefault("userId", ""));
            String officerId = String.valueOf(claims.getOrDefault("officerId", ""));
            String policeCode = String.valueOf(claims.getOrDefault("officialPoliceId", ""));

            ServerHttpRequest mutated = exchange.getRequest().mutate()
                    .header("X-Auth-Phone", phone)
                    .header("X-Auth-Role", role)
                    .header("X-Auth-User-Id", userId)
                    .header("X-Auth-Officer-Id", officerId)
                    .header("X-Auth-Police-Code", policeCode)
                    .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        }

        return chain.filter(exchange);
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] bytes = ("{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private Map<String, Object> parseAndValidate(String token) {
        try {
            if (token.isBlank()) return null;
            String[] parts = token.split("\\.");
            if (parts.length != 3) return null;
            String signingInput = parts[0] + "." + parts[1];
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            String expectedSig = B64_URL.encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            Map<String, Object> claims = objectMapper.readValue(B64_DECODER.decode(parts[1]), new TypeReference<>() {});
            if (claims.get("exp") instanceof Number exp && Instant.now().getEpochSecond() >= exp.longValue()) {
                return null;
            }
            return claims;
        } catch (Exception e) {
            return null;
        }
    }
}
