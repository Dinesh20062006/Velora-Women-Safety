package com.velora.sosservice;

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
        "spring.datasource.url=jdbc:h2:mem:sosdb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "velora.services.user-url=http://localhost:19999",
        "velora.services.notification-url=http://localhost:19999"
})
class SosServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void triggerAssignAndPoliceAcknowledgeFlow() throws Exception {
        String created = mockMvc.perform(post("/api/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919999999999\",\"latitude\":11.2,\"longitude\":78.1,\"notes\":\"Help\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();

        String id = mapper.readTree(created).get("id").asText();

        // Unassigned officer cannot access SOS
        mockMvc.perform(get("/api/police/sos/" + id)
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1"))
                .andExpect(status().isForbidden());

        // Assign SOS to off-1
        mockMvc.perform(put("/api/sos/" + id + "/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"policeOfficerId\":\"off-1\",\"officialPoliceId\":\"TN-POL-101\",\"officerName\":\"Kavya\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OFFICER_ASSIGNED"));

        // Authorized officer acknowledges and resolves SOS
        mockMvc.perform(put("/api/police/sos/" + id + "/acknowledge")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1")
                        .header("X-Auth-Police-Code", "TN-POL-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"responseNotes\":\"Patrol unit en route\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));

        mockMvc.perform(put("/api/police/sos/" + id + "/status")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1")
                        .header("X-Auth-Police-Code", "TN-POL-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"responseNotes\":\"User safe\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Trigger nearby SOS -> Police nearby endpoint shows it & claim succeeds
        String near = mockMvc.perform(post("/api/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+919888888888\",\"latitude\":11.219,\"longitude\":78.168,\"notes\":\"Nearby SOS\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String nearId = mapper.readTree(near).get("id").asText();

        mockMvc.perform(get("/api/police/sos/nearby?lat=11.22&lng=78.17&radiusKm=10")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(nearId));

        mockMvc.perform(put("/api/police/sos/" + nearId + "/claim")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-2")
                        .header("X-Auth-Police-Code", "TN-POL-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"responseNotes\":\"Claimed nearby alert\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"))
                .andExpect(jsonPath("$.assignedOfficerId").value("off-2"));
    }
}
