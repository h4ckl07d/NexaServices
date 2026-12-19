package com.nexaservices.admin;

import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.audit.AuditService;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AdminControllerIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AuditService auditService;
    @MockitoBean private JavaMailSender mailSender;

    private User customer;
    private User agent;
    private User admin;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM ticket_messages");
        jdbcTemplate.update("DELETE FROM support_tickets");
        jdbcTemplate.update("DELETE FROM audit_logs");
        jdbcTemplate.update("DELETE FROM documents");
        jdbcTemplate.update("DELETE FROM invoices");
        jdbcTemplate.update("DELETE FROM password_reset_tokens");
        jdbcTemplate.update("DELETE FROM user_roles");
        userRepository.deleteAll();

        customer = saveUser("admin-customer@example.test", "CUSTOMER");
        agent = saveUser("admin-agent@example.test", "SUPPORT_AGENT");
        admin = saveUser("admin-operator@example.test", "ADMIN");
    }

    @Test
    void administratorCanViewDashboardUsersAndAuditLogsWithoutSensitiveFields() throws Exception {
        auditService.record(admin.getId(), "SYNTHETIC_TEST_EVENT", "Synthetic audit record", "127.0.0.1");
        mockMvc.perform(get("/api/v1/admin/dashboard").with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.activeUsers").value(3))
                .andExpect(jsonPath("$.customers").value(1))
                .andExpect(jsonPath("$.supportAgents").value(1))
                .andExpect(jsonPath("$.administrators").value(1));

        mockMvc.perform(get("/api/v1/admin/users").with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].sessionId").doesNotExist())
                .andExpect(jsonPath("$.content[0].resetToken").doesNotExist());
        mockMvc.perform(get("/api/v1/admin/users/{id}", customer.getId())
                        .with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(customer.getId().toString()))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/v1/admin/audit").with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventType").value("SYNTHETIC_TEST_EVENT"))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].sessionId").doesNotExist())
                .andExpect(jsonPath("$.content[0].resetToken").doesNotExist());
    }

    @Test
    void administratorCanChangeAccountStateAndRolesAndChangesAreAudited() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/{id}/status", customer.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", customer.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"roles\":[\"CUSTOMER\",\"SUPPORT_AGENT\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2));

        Integer accountAudits = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE actor_id = ? AND event_type = ?",
                Integer.class, admin.getId(), "ADMIN_ACCOUNT_STATUS_CHANGED");
        Integer roleAudits = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE actor_id = ? AND event_type = ?",
                Integer.class, admin.getId(), "ADMIN_USER_ROLES_CHANGED");
        org.assertj.core.api.Assertions.assertThat(accountAudits).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(roleAudits).isEqualTo(1);
    }

    @Test
    void rejectsInvalidRolesAndProtectsCurrentAndLastAdministrator() throws Exception {
        mockMvc.perform(put("/api/v1/admin/users/{id}/status", admin.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"enabled\":false}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", admin.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"roles\":[\"CUSTOMER\"]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", customer.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"roles\":[]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/users/{id}/roles", customer.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"roles\":[\"ROOT\"]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void customerAndAgentCannotAccessAnyAdministrativeEndpoint() throws Exception {
        for (User nonAdmin : new User[]{customer, agent}) {
            var identity = user(AppUserPrincipal.from(nonAdmin));
            mockMvc.perform(get("/api/v1/admin/dashboard").with(identity)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/users").with(identity)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/users/{id}", customer.getId()).with(identity))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/v1/admin/users/{id}/status", customer.getId()).with(identity).with(csrf())
                            .contentType("application/json").content("{\"enabled\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/v1/admin/users/{id}/roles", customer.getId()).with(identity).with(csrf())
                            .contentType("application/json").content("{\"roles\":[\"ADMIN\"]}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/tickets").with(identity)).andExpect(status().isForbidden());
            mockMvc.perform(get("/api/v1/admin/audit").with(identity)).andExpect(status().isForbidden());
        }
    }

    private User saveUser(String email, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode("synthetic-admin-test"), "Synthetic", roleName, null);
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }
}
