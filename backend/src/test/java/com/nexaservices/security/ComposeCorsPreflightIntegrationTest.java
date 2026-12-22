package com.nexaservices.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The Docker Compose lab serves the UI on localhost:8080 (same origin as the
 * proxied API). Browser POSTs still send an Origin header and trigger a CORS
 * preflight, so the published app origin must be allowed.
 */
@SpringBootTest(properties = "app.cors.allowed-origins=http://localhost:8080,http://127.0.0.1:8080")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class ComposeCorsPreflightIntegrationTest {

    @Autowired private MockMvc mockMvc;

    @Test
    void loginPreflightFromPublishedAppOriginIsAllowed() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:8080")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-xsrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8080"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }
}
