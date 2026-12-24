package com.velora.userservice;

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
        "spring.datasource.url=jdbc:h2:mem:userdb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class UserServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void profileContactsAndPoliceApprovalFlow() throws Exception {
        mockMvc.perform(get("/api/users/+919876543210"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"));

        mockMvc.perform(post("/api/users/+919876543210/contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Priya\",\"phone\":\"+919888877777\",\"relationship\":\"Sister\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priya"));

        String createdPolice = mockMvc.perform(post("/api/users/police")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"officialPoliceId\":\"TN-POL-101\",\"fullName\":\"Inspector Kavya\",\"email\":\"kavya@police.gov\",\"contactNumber\":\"+919777766666\",\"password\":\"Pass@123\",\"approved\":false}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountStatus").value("PENDING_APPROVAL"))
                .andReturn().getResponse().getContentAsString();

        String officerId = mapper.readTree(createdPolice).get("id").asText();

        // Unapproved police officer cannot log in
        mockMvc.perform(post("/api/users/police/verify-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"officialPoliceId\":\"TN-POL-101\",\"identifier\":\"kavya@police.gov\",\"password\":\"Pass@123\"}"))
                .andExpect(status().isForbidden());

        // Admin approves officer
        mockMvc.perform(put("/api/users/police/" + officerId + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountStatus\":\"APPROVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountStatus").value("APPROVED"));

        // Approved officer credentials succeed
        mockMvc.perform(post("/api/users/police/verify-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"officialPoliceId\":\"TN-POL-101\",\"identifier\":\"kavya@police.gov\",\"password\":\"Pass@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("POLICE"));
    }

    @Test
    void passwordSignupRequiresOneTimeOtpThenAllowsDirectLogin() throws Exception {
        mockMvc.perform(post("/api/users/register-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Divya\",\"email\":\"divya@example.com\",\"phone\":\"+919123456789\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneVerified").value(false));

        // Login blocked before one-time OTP verification
        mockMvc.perform(post("/api/users/verify-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"+919123456789\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isForbidden());

        // OTP marks phone verified
        mockMvc.perform(post("/api/users/+919123456789/mark-verified"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneVerified").value(true));

        // Duplicate registration blocked (409)
        mockMvc.perform(post("/api/users/register-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Divya\",\"phone\":\"+919123456789\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isConflict());

        // Subsequent logins succeed directly with phone or email + password (no OTP)
        mockMvc.perform(post("/api/users/verify-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"9123456789\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Divya"));

        mockMvc.perform(post("/api/users/verify-credentials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"divya@example.com\",\"password\":\"WrongPass\"}"))
                .andExpect(status().isUnauthorized());
    }
}
