package com.velora.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayTests {

    @Autowired
    private WebTestClient webClient;

    @Test
    void gatewayHealthAndRoleGuards() {
        webClient.get().uri("/api/gateway/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");

        webClient.get().uri("/api/admin/summary")
                .exchange()
                .expectStatus().isUnauthorized();

        webClient.get().uri("/api/police/dashboard")
                .exchange()
                .expectStatus().isUnauthorized();
    }
}
