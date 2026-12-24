package com.velora.incidentservice;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:incidentdb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "velora.services.notification-url=http://localhost:19999",
        "velora.upload.dir=./target/test-uploads"
})
class IncidentServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void attachmentAclAndPoliceAssignmentAuditFlow() throws Exception {
        MockMultipartFile img = new MockMultipartFile("files", "lamp.png", "image/png", new byte[]{1, 2, 3, 4});
        String created = mockMvc.perform(multipart("/api/incidents")
                        .file(img)
                        .param("title", "Broken Streetlight")
                        .param("description", "Street is dark")
                        .param("category", "STREETLIGHT")
                        .param("location", "Namakkal")
                        .param("severity", "HIGH")
                        .header("X-Auth-Phone", "+919999999999"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = mapper.readTree(created);
        String id = root.get("id").asText();
        String attId = root.get("attachments").get(0).get("id").asText();

        // Unauthorized user cannot access attachment
        mockMvc.perform(get("/api/incidents/attachments/" + attId)
                        .header("X-Auth-Role", "USER")
                        .header("X-Auth-Phone", "+910000000000"))
                .andExpect(status().isForbidden());

        // Owner user can access attachment
        mockMvc.perform(get("/api/incidents/attachments/" + attId)
                        .header("X-Auth-Role", "USER")
                        .header("X-Auth-Phone", "+919999999999"))
                .andExpect(status().isOk());

        // Assign to officer-1
        mockMvc.perform(put("/api/incidents/" + id + "/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"policeOfficerId\":\"off-1\",\"officialPoliceId\":\"TN-POL-101\",\"officerName\":\"Inspector Kavya\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        // Different officer cannot view unassigned case
        mockMvc.perform(get("/api/police/incidents/" + id)
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-2"))
                .andExpect(status().isForbidden());

        // Assigned officer accepts and updates status with audit history
        mockMvc.perform(put("/api/police/incidents/" + id + "/accept")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1")
                        .header("X-Auth-Police-Code", "TN-POL-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INVESTIGATION_IN_PROGRESS"));

        mockMvc.perform(put("/api/police/incidents/" + id + "/status")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1")
                        .header("X-Auth-Police-Code", "TN-POL-101")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\",\"actionDescription\":\"Streetlight repaired and verified\",\"notes\":\"Coordinated with municipal team\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(get("/api/police/cases/history")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.actionHistory").isArray());
    }

    @Test
    void userReportToPoliceAcceptToAdminZoneMapFlow() throws Exception {
        String created = mockMvc.perform(post("/api/incidents/json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Dark Alley\",\"description\":\"No lights\",\"location\":\"Main Road\",\"latitude\":11.22,\"longitude\":78.17}")
                        .header("X-Auth-Phone", "+919876543210"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String id = mapper.readTree(created).get("id").asText();

        // Police sees incoming user complaint and accepts -> reaches Admin
        mockMvc.perform(get("/api/police/incidents")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == '" + id + "')]").exists());

        mockMvc.perform(put("/api/police/incidents/" + id + "/accept")
                        .header("X-Auth-Role", "POLICE")
                        .header("X-Auth-Officer-Id", "off-9")
                        .header("X-Auth-Police-Code", "TN-POL-101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policeAccepted").value(true));

        // Admin marks RED zone
        mockMvc.perform(put("/api/incidents/" + id + "/zone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"zone\":\"RED\",\"zoneNotes\":\"High risk after sunset\"}")
                        .header("X-Auth-Phone", "+919999999990"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zone").value("RED"));

        // Map zone endpoint returns marked zone
        mockMvc.perform(get("/api/incidents/zones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].zone").value("RED"));
    }
}
