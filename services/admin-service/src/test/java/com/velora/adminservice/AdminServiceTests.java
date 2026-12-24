package com.velora.adminservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "velora.services.auth-url=http://localhost:19991",
        "velora.services.user-url=http://localhost:19992",
        "velora.services.incident-url=http://localhost:19993",
        "velora.services.sos-url=http://localhost:19994",
        "velora.services.route-url=http://localhost:19995",
        "velora.services.chatbot-url=http://localhost:19996",
        "velora.services.notification-url=http://localhost:19997",
        "velora.services.ml-url=http://localhost:19998"
})
class AdminServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void enforcesAdminRoleAndAggregatesSummary() throws Exception {
        mockMvc.perform(get("/api/admin/summary").header("X-Auth-Role", "USER"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/summary").header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("Velora Admin"))
                .andExpect(jsonPath("$.servicesHealth").isArray());
    }
}
