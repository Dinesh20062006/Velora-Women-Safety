package com.velora.routeservice;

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
        "spring.datasource.url=jdbc:h2:mem:routedb_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "velora.ml.url=http://localhost:19999",
        "velora.google.maps-api-key="
})
class RouteServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void analyzeComparesRoutesAndPersistsHistory() throws Exception {
        String body = """
                {
                  "source": "Bus Stand",
                  "destination": "Campus",
                  "routes": [
                    {"name": "Dark Lane", "lighting": 0.2, "cctv": 0.2, "crowd": 0.2, "policeProximity": 0.2, "emergencyProximity": 0.2},
                    {"name": "Main Avenue", "lighting": 0.9, "cctv": 0.8, "crowd": 0.8, "policeProximity": 0.9, "emergencyProximity": 0.8}
                  ]
                }
                """;
        mockMvc.perform(post("/api/routes/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendedRoute").value("Main Avenue"))
                .andExpect(jsonPath("$.routes[0].recommended").value(true));

        mockMvc.perform(get("/api/routes/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].source").value("Bus Stand"));

        mockMvc.perform(get("/api/routes/preview").param("source", "A").param("destination", "B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("A"))
                .andExpect(jsonPath("$.routes").isArray());

        mockMvc.perform(get("/api/routes/places").param("q", "Namakkal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
