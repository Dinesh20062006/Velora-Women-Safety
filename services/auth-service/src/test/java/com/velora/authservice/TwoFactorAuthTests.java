package com.velora.authservice;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:twofactordb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "velora.services.user-url=http://localhost:19999",
        "velora.services.notification-url=http://localhost:19999",
        "velora.sms.twofactor-api-key=test-2factor-key"
})
class TwoFactorAuthTests {

    private static HttpServer mockServer;

    @DynamicPropertySource
    static void registerTwoFactorBaseUrl(DynamicPropertyRegistry registry) throws IOException {
        mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        mockServer.createContext("/test-2factor-key/SMS/919876543210/AUTOGEN", exchange -> {
            byte[] body = "{\"Status\":\"Success\",\"Details\":\"SESSION-123456\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        mockServer.createContext("/test-2factor-key/SMS/VERIFY/SESSION-123456/654321", exchange -> {
            byte[] body = "{\"Status\":\"Success\",\"Details\":\"OTP Matched\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        mockServer.createContext("/test-2factor-key/SMS/VERIFY/SESSION-123456/000000", exchange -> {
            byte[] body = "{\"Status\":\"Error\",\"Details\":\"OTP Mismatch\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(400, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        mockServer.start();
        registry.add("velora.sms.twofactor-base-url",
                () -> "http://127.0.0.1:" + mockServer.getAddress().getPort());
    }

    @AfterAll
    static void stopServer() {
        if (mockServer != null) {
            mockServer.stop(0);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void twoFactorAutogenAndVerifyFlow() throws Exception {
        mockMvc.perform(get("/api/auth/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.twoFactorConfigured").value(true))
                .andExpect(jsonPath("$.mode").value("TWOFACTOR_SMS"));

        mockMvc.perform(post("/api/auth/send-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"9876543210\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.mode").value("TWOFACTOR_SMS"))
                .andExpect(jsonPath("$.smsDelivery").value(true))
                .andExpect(jsonPath("$.phone").value("+919876543210"))
                .andExpect(jsonPath("$.devOtp").doesNotExist());

        // Wrong OTP returns 401 Unauthorized
        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919876543210\",\"otp\":\"000000\"}"))
                .andExpect(status().isUnauthorized());

        // Correct OTP verifies via 2Factor session and issues JWT
        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"9876543210\",\"otp\":\"654321\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.mode").value("TWOFACTOR_SMS"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Reuse of verified OTP fails
        mockMvc.perform(post("/api/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919876543210\",\"otp\":\"654321\"}"))
                .andExpect(status().isUnauthorized());
    }
}
