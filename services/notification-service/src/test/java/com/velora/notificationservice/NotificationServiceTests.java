package com.velora.notificationservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:notificationdb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class NotificationServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void createSosDispatchAndMarkRead() throws Exception {
        String created = mockMvc.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919999999999\",\"title\":\"Test\",\"type\":\"SAFETY_UPDATE\",\"message\":\"Alert\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deliveryStatus").value("DELIVERED_IN_APP"))
                .andReturn().getResponse().getContentAsString();

        String id = mapper.readTree(created).get("id").asText();
        mockMvc.perform(patch("/api/notifications/" + id + "/read"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readFlag").value(true));

        mockMvc.perform(post("/api/notifications/sos-dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919999999999\",\"latitude\":11.2,\"longitude\":78.1,\"contacts\":[{\"name\":\"Priya\",\"phone\":\"+919888877777\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dispatchedCount").value(1))
                .andExpect(jsonPath("$.dispatchMode").value("DEV_MODE_LOGGED"));
    }
}
