package com.nexaservices.ratelimit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "app.rate-limit.reset-request.capacity=1",
        "app.rate-limit.reset-confirm.capacity=1"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PasswordResetRateLimitIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private InMemoryRateLimiter rateLimiter;
    @MockitoBean private JavaMailSender mailSender;

    @BeforeEach
    void resetBuckets() {
        rateLimiter.clear();
    }

    @Test
    void resetRequestReturns429AfterConfiguredCapacity() throws Exception {
        postResetRequest().andExpect(status().isAccepted());
        postResetRequest()
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.error").value("Too Many Requests"));
    }

    @Test
    void resetConfirmReturns429AfterConfiguredCapacity() throws Exception {
        postResetConfirm().andExpect(status().isBadRequest());
        postResetConfirm()
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    private org.springframework.test.web.servlet.ResultActions postResetRequest() throws Exception {
        return mockMvc.perform(post("/api/v1/auth/password-reset/request").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"rate-limit@example.test\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions postResetConfirm() throws Exception {
        return mockMvc.perform(post("/api/v1/auth/password-reset/confirm").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"not-a-token\",\"newPassword\":\"Replacement-Password-123!\"}"));
    }
}
