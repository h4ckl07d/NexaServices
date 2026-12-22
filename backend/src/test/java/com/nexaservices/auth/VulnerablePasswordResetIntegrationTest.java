package com.nexaservices.auth;

import com.nexaservices.config.AppProperties;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class VulnerablePasswordResetIntegrationTest {
    private static final String INITIAL_PASSWORD = "Initial-Password-123!";
    private static final String FIRST_REPLACEMENT = "First-Replacement-456!";
    private static final String SECOND_REPLACEMENT = "Second-Replacement-789!";
    private static final String NON_LAB_EMAIL = "regular-reset@example.test";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AppProperties appProperties;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private JavaMailSender mailSender;

    private String labEmail;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM password_reset_tokens");
        jdbcTemplate.update("DELETE FROM user_roles");
        jdbcTemplate.update("DELETE FROM users");
        clearInvocations(mailSender);
        labEmail = appProperties.getLab().getResetAccountEmails().stream()
                .findFirst()
                .orElseThrow();
    }

    @Test
    void labAccountResetTokenCanBeReused() throws Exception {
        register(labEmail, INITIAL_PASSWORD);
        String rawToken = requestAndReadResetToken(labEmail);
        assertThat(tokenRepository.findById(tokenId(rawToken)).orElseThrow().getTokenHash())
                .isNotEqualTo(rawToken);

        confirm(rawToken, FIRST_REPLACEMENT).andExpect(status().isOk());
        assertPassword(labEmail, FIRST_REPLACEMENT);
        confirm(rawToken, SECOND_REPLACEMENT).andExpect(status().isOk());
        assertPassword(labEmail, SECOND_REPLACEMENT);
    }

    @Test
    void nonLabAccountResetTokenRemainsSingleUse() throws Exception {
        register(NON_LAB_EMAIL, INITIAL_PASSWORD);
        String rawToken = requestAndReadResetToken(NON_LAB_EMAIL);

        confirm(rawToken, FIRST_REPLACEMENT).andExpect(status().isOk());
        assertPassword(NON_LAB_EMAIL, FIRST_REPLACEMENT);
        confirm(rawToken, SECOND_REPLACEMENT)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Reset token is invalid or expired"));
        assertPassword(NON_LAB_EMAIL, FIRST_REPLACEMENT);
    }

    @Test
    void expiredAndTamperedLabTokensAreStillRejected() throws Exception {
        register(labEmail, INITIAL_PASSWORD);
        String expiredToken = requestAndReadResetToken(labEmail);
        PasswordResetToken stored = tokenRepository.findById(tokenId(expiredToken)).orElseThrow();
        stored.setExpiresAt(Instant.now().minusSeconds(1));
        tokenRepository.saveAndFlush(stored);
        confirm(expiredToken, FIRST_REPLACEMENT)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Reset token is invalid or expired"));
        assertPassword(labEmail, INITIAL_PASSWORD);

        clearInvocations(mailSender);
        String validToken = requestAndReadResetToken(labEmail);
        String tampered = validToken.substring(0, validToken.length() - 1)
                + (validToken.endsWith("A") ? "B" : "A");
        confirm(tampered, FIRST_REPLACEMENT)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Reset token is invalid or expired"));
        assertPassword(labEmail, INITIAL_PASSWORD);
    }

    @Test
    void resetRequestStillReturnsGenericResponseAndKeepsRawTokenInEmailOnly() throws Exception {
        register(labEmail, INITIAL_PASSWORD);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/password-reset/request").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + labEmail + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain("token");
        org.mockito.ArgumentCaptor<SimpleMailMessage> message =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        assertThat(message.getValue().getText()).contains("token=");
    }

    private void register(String email, String password) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Lab\",\"lastName\":\"User\",\"email\":\""
                                + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated());
    }

    private String requestAndReadResetToken(String email) throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset/request").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted());
        org.mockito.ArgumentCaptor<SimpleMailMessage> message =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        Matcher matcher = Pattern.compile("token=([^\\s]+)").matcher(message.getValue().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private org.springframework.test.web.servlet.ResultActions confirm(String token, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/password-reset/confirm").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}"));
    }

    private void assertPassword(String email, String expected) {
        assertThat(passwordEncoder.matches(expected,
                userRepository.findByEmailIgnoreCase(email).orElseThrow().getPasswordHash())).isTrue();
    }

    private UUID tokenId(String rawToken) {
        return UUID.fromString(rawToken.substring(0, rawToken.indexOf('.')));
    }
}
