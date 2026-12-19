package com.nexaservices.auth;

import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AuthIntegrationTests {

    private static final String PASSWORD = "Customer-Password-123!";
    private static final String EMAIL = "auth.integration@example.test";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private org.springframework.security.web.authentication.session.SessionAuthenticationStrategy sessionAuthenticationStrategy;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockitoBean private JavaMailSender mailSender;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM password_reset_tokens");
        jdbcTemplate.update("DELETE FROM user_roles");
        jdbcTemplate.update("DELETE FROM users");
        clearInvocations(mailSender);
    }

    @Test
    void registrationCreatesCustomerWithHashedPasswordAndAuthenticatedSession() throws Exception {
        MockHttpSession preAuthenticationSession = new MockHttpSession();

        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .session(preAuthenticationSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Ada","lastName":"Customer","email":"%s",
                                 "password":"%s","role":"ADMIN","roles":["ADMIN"]}
                                """.formatted(EMAIL, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("CUSTOMER")))
                .andReturn();

        var user = userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(user.getRoles()).extracting("name").containsExactly("CUSTOMER");

        MockHttpSession authenticatedSession = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(authenticatedSession).isNotNull();
        assertThat(authenticatedSession).isNotNull();
        assertThat(sessionAuthenticationStrategy)
                .isInstanceOf(org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy.class);
        mockMvc.perform(get("/api/v1/users/me").session(authenticatedSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId().toString()));
    }

    @Test
    void duplicateEmailIsRejectedCaseInsensitively() throws Exception {
        register(EMAIL, PASSWORD);

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(EMAIL.toUpperCase(), PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists"));
    }

    @Test
    void loginCreatesFreshPersistentSessionAndRejectsBadCredentialsGenerically() throws Exception {
        register(EMAIL, PASSWORD);
        MockHttpSession priorSession = new MockHttpSession();

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .session(priorSession)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(EMAIL, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andReturn();

        MockHttpSession authenticatedSession = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(authenticatedSession).isNotNull();
        mockMvc.perform(get("/api/v1/users/me").session(authenticatedSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));

        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(EMAIL, "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
        mockMvc.perform(post("/api/v1/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("missing@example.test", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void logoutInvalidatesTheServerSessionAndExpiresCookie() throws Exception {
        MvcResult registration = register(EMAIL, PASSWORD);
        MockHttpSession session = (MockHttpSession) registration.getRequest().getSession(false);

        mockMvc.perform(post("/api/v1/auth/logout").session(session).with(csrf()))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.containsString("JSESSIONID="))))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .stringValues("Set-Cookie", org.hamcrest.Matchers.hasItem(
                                org.hamcrest.Matchers.containsString("Max-Age=0"))));

        mockMvc.perform(get("/api/v1/users/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void csrfIsRequiredForStateChangingRequestsAndCookieHeaderPairWorks() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(EMAIL, PASSWORD)))
                .andExpect(status().isForbidden());

        MvcResult csrfResponse = mockMvc.perform(get("/api/v1/health")).andExpect(status().isOk()).andReturn();
        var csrfCookie = csrfResponse.getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();

        mockMvc.perform(post("/api/v1/auth/register")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(EMAIL, PASSWORD)))
                .andExpect(status().isCreated());
    }

    @Test
    void profileUpdateIgnoresEmailAndOnlyChangesPermittedFields() throws Exception {
        MvcResult registration = register(EMAIL, PASSWORD);
        MockHttpSession session = (MockHttpSession) registration.getRequest().getSession(false);

        mockMvc.perform(put("/api/v1/users/me").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Updated\",\"lastName\":\"Customer\",\"phone\":\"555-0100\","
                                + "\"email\":\"other@example.test\",\"roles\":[\"ADMIN\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.firstName").value("Updated"))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("CUSTOMER")));
    }

    @Test
    void passwordResetRequestIsGenericAndDoesNotReturnTheRawToken() throws Exception {
        register(EMAIL, PASSWORD);
        String knownBody = resetRequest(EMAIL).getResponse().getContentAsString();
        String unknownBody = resetRequest("unknown@example.test").getResponse().getContentAsString();

        assertThat(knownBody).isEqualTo(unknownBody);
        assertThat(knownBody).doesNotContain("token");
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    @Test
    void expiredResetTokenIsRejected() throws Exception {
        register(EMAIL, PASSWORD);
        String rawToken = requestAndReadResetToken();
        var token = tokenRepository.findById(tokenId(rawToken)).orElseThrow();
        token.setExpiresAt(Instant.now().minusSeconds(1));
        tokenRepository.saveAndFlush(token);

        mockMvc.perform(post("/api/v1/auth/password-reset/confirm").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetConfirmJson(rawToken, "Replacement-Password-456!")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Reset token is invalid or expired"));
        assertThat(passwordEncoder.matches(PASSWORD,
                userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow().getPasswordHash())).isTrue();
    }

    @Test
    void resetTokenCanBeUsedOnlyOnceAndOnlyItsHashIsStored() throws Exception {
        register(EMAIL, PASSWORD);
        String rawToken = requestAndReadResetToken();
        var storedToken = tokenRepository.findById(tokenId(rawToken)).orElseThrow();
        assertThat(storedToken.getTokenHash()).isNotEqualTo(rawToken);

        mockMvc.perform(post("/api/v1/auth/password-reset/confirm").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetConfirmJson(rawToken, "Replacement-Password-456!")))
                .andExpect(status().isOk());

        assertThat(passwordEncoder.matches("Replacement-Password-456!",
                userRepository.findByEmailIgnoreCase(EMAIL).orElseThrow().getPasswordHash())).isTrue();
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetConfirmJson(rawToken, "Another-Password-789!")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Reset token is invalid or expired"));
    }

    private MvcResult register(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationJson(email, password)))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private MvcResult resetRequest(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/password-reset/request").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isAccepted())
                .andReturn();
    }

    private String requestAndReadResetToken() throws Exception {
        resetRequest(EMAIL);
        org.mockito.ArgumentCaptor<SimpleMailMessage> message = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        Matcher matcher = Pattern.compile("token=([^\\s]+)").matcher(message.getValue().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private String registrationJson(String email, String password) {
        return "{\"firstName\":\"Ada\",\"lastName\":\"Customer\",\"email\":\"" + email
                + "\",\"password\":\"" + password + "\"}";
    }

    private String loginJson(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String resetConfirmJson(String token, String password) {
        return "{\"token\":\"" + token + "\",\"newPassword\":\"" + password + "\"}";
    }

    private java.util.UUID tokenId(String rawToken) {
        return java.util.UUID.fromString(rawToken.substring(0, rawToken.indexOf('.')));
    }
}
