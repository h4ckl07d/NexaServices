package com.nexaservices;

import com.nexaservices.config.AppMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the application context loads successfully in SECURE mode
 * and that the AppMode bean resolves correctly.
 *
 * <p>Uses the 'test' profile which disables Flyway's database connection
 * requirement and sets safe defaults.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(NexaServicesApplicationTests.TestOnlyApiConfiguration.class)
class NexaServicesApplicationTests {

    @Autowired
    private AppMode appMode;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoads() {
        // The Spring context must load without errors
    }

    @Test
    void appModeDefaultsToSecure() {
        assertThat(appMode).isEqualTo(AppMode.SECURE);
    }

    @Test
    void healthEndpointReportsDatabaseConnectivity() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    void validationErrorsUseTheStandardErrorResponse() throws Exception {
        mockMvc.perform(post("/api/v1/_test/validation")
                        .with(user("test-user"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("name: must not be blank"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void resourceErrorsUseTheStandardErrorResponse() throws Exception {
        mockMvc.perform(get("/api/v1/_test/not-found").with(user("test-user")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Synthetic resource not found"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void unexpectedErrorsDoNotLeakInternalMessages() throws Exception {
        mockMvc.perform(get("/api/v1/_test/internal-error").with(user("test-user")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    void corsAllowsTheLocalReactDevelopmentOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestOnlyApiConfiguration {
        @Bean
        TestOnlyController testOnlyController() {
            return new TestOnlyController();
        }
    }

    @RestController
    @RequestMapping("/api/v1/_test")
    static class TestOnlyController {
        @PostMapping("/validation")
        Map<String, String> validate(@Valid @RequestBody TestPayload payload) {
            return Map.of("name", payload.name());
        }

        @GetMapping("/not-found")
        void notFound() {
            throw new com.nexaservices.exception.ResourceNotFoundException("Synthetic resource not found");
        }

        @GetMapping("/internal-error")
        void internalError() {
            throw new IllegalStateException("internal detail must not be returned");
        }
    }

    record TestPayload(@NotBlank(message = "must not be blank") String name) {
    }
}
