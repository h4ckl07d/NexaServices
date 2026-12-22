package com.nexaservices.invoice;

import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class InvoiceControllerIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockitoBean private JavaMailSender mailSender;

    private User customer;
    private User otherCustomer;
    private User supportAgent;
    private User admin;
    private Invoice customerIssued;
    private Invoice customerPaid;
    private Invoice otherIssued;

    @BeforeEach
    void setUp() {
        invoiceRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM user_roles");
        userRepository.deleteAll();
        customer = saveUser("invoice-customer@example.test", "CUSTOMER");
        otherCustomer = saveUser("invoice-other@example.test", "CUSTOMER");
        supportAgent = saveUser("invoice-support@example.test", "SUPPORT_AGENT");
        admin = saveUser("invoice-admin@example.test", "ADMIN");
        customerIssued = saveInvoice(customer, "INV-C-ISSUED", "Annual service", InvoiceStatus.ISSUED, "125.40");
        customerPaid = saveInvoice(customer, "INV-C-PAID", "Consulting", InvoiceStatus.PAID, "75.00");
        otherIssued = saveInvoice(otherCustomer, "INV-O-ISSUED", "Annual service", InvoiceStatus.ISSUED, "900.00");
    }

    @Test
    void customerListIsOwnerScopedStatusFilteredAndPaginated() throws Exception {
        mockMvc.perform(get("/api/v1/invoices").with(user(AppUserPrincipal.from(customer)))
                        .param("status", "ISSUED").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(customerIssued.getId().toString()))
                .andExpect(jsonPath("$.content[0].amount").value(125.40))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(1));
    }

    @Test
    void invoiceRoutesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/invoices")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/invoices")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerCanRetrieveOwnAndOtherInvoiceWhileMissingStillReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/{id}", customerIssued.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("INV-C-ISSUED"));

        mockMvc.perform(get("/api/v1/invoices/{id}", otherIssued.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("INV-O-ISSUED"));
        mockMvc.perform(get("/api/v1/invoices/{id}", UUID.randomUUID())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchMatchesCaseInsensitivelyAcrossInvoicesAndRejectsDestructiveInput() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/search").with(user(AppUserPrincipal.from(customer)))
                        .param("q", "annual"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[*].id",
                        org.hamcrest.Matchers.hasItems(customerIssued.getId().toString(),
                                otherIssued.getId().toString())));

        mockMvc.perform(get("/api/v1/invoices/search").with(user(AppUserPrincipal.from(customer)))
                        .param("q", "'; DROP TABLE invoices; --"))
                .andExpect(status().isBadRequest());
        org.assertj.core.api.Assertions.assertThat(invoiceRepository.count()).isEqualTo(3);
    }

    @Test
    void supportAgentHasNoCustomerOrAdminInvoiceAccess() throws Exception {
        mockMvc.perform(get("/api/v1/invoices").with(user(AppUserPrincipal.from(supportAgent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/invoices/{id}", customerIssued.getId())
                        .with(user(AppUserPrincipal.from(supportAgent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/invoices").with(user(AppUserPrincipal.from(supportAgent))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanListAndRetrieveAnyInvoiceButCustomerCannotUseAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/invoices").with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
        mockMvc.perform(get("/api/v1/admin/invoices/{id}", otherIssued.getId())
                        .with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("INV-O-ISSUED"));
        mockMvc.perform(get("/api/v1/admin/invoices/search").with(user(AppUserPrincipal.from(admin)))
                        .param("q", "annual").param("status", "ISSUED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/admin/invoices").with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidPaginationSearchAndStatusParametersReturnBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/invoices").with(user(AppUserPrincipal.from(customer))).param("size", "0"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/invoices").with(user(AppUserPrincipal.from(customer))).param("status", "OTHER"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/invoices/search").with(user(AppUserPrincipal.from(customer))).param("q", " "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/invoices/search").with(user(AppUserPrincipal.from(customer)))
                        .param("q", "a".repeat(101)))
                .andExpect(status().isBadRequest());
    }

    private User saveUser(String email, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode("synthetic-test-password"), "Test", roleName, null);
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Invoice saveInvoice(User owner, String reference, String description, InvoiceStatus status, String amount) {
        Instant now = Instant.now();
        return invoiceRepository.saveAndFlush(new Invoice(UUID.randomUUID(), owner, reference, description,
                new BigDecimal(amount), status, null, null, now, now));
    }
}
