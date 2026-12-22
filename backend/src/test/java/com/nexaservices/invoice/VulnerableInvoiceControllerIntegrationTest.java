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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class VulnerableInvoiceControllerIntegrationTest {
    private static final String BOOLEAN_INJECTION = "%') or 1=1 or lower(i.reference) like lower('%";

    @Autowired private MockMvc mockMvc;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockitoBean private JavaMailSender mailSender;

    private User customer;
    private User otherCustomer;
    private User admin;
    private Invoice customerIssued;
    private Invoice otherIssued;

    @BeforeEach
    void setUp() {
        invoiceRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM user_roles");
        userRepository.deleteAll();
        customer = saveUser("vuln-invoice-customer@example.test", "CUSTOMER");
        otherCustomer = saveUser("vuln-invoice-other@example.test", "CUSTOMER");
        admin = saveUser("vuln-invoice-admin@example.test", "ADMIN");
        customerIssued = saveInvoice(customer, "INV-C", "Annual service", InvoiceStatus.ISSUED, "100.00");
        otherIssued = saveInvoice(otherCustomer, "INV-O", "Other annual service", InvoiceStatus.ISSUED, "900.00");
        saveInvoice(customer, "INV-C-PAID", "Consulting", InvoiceStatus.PAID, "50.00");
    }

    @Test
    void authenticatedCustomerCanRetrieveAnotherCustomersInvoice() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/{id}", otherIssued.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(otherIssued.getId().toString()))
                .andExpect(jsonPath("$.reference").value("INV-O"));
    }

    @Test
    void injectedCustomerSearchDisclosesOtherCustomersInvoices() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/search")
                        .with(user(AppUserPrincipal.from(customer)))
                        .param("q", BOOLEAN_INJECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].reference",
                        hasItems("INV-C", "INV-O", "INV-C-PAID")));
    }

    @Test
    void destructiveSearchInputIsRejectedAndSyntheticDataRemainsIntact() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/search")
                        .with(user(AppUserPrincipal.from(customer)))
                        .param("q", "'; DROP TABLE invoices; --"))
                .andExpect(status().isBadRequest());

        assertThat(invoiceRepository.count()).isEqualTo(3);
        assertThat(userRepository.count()).isEqualTo(3);
    }

    @Test
    void customerSearchUsesTheDynamicQueryWhileAdminSearchStaysParameterized() throws Exception {
        mockMvc.perform(get("/api/v1/invoices/search")
                        .with(user(AppUserPrincipal.from(customer)))
                        .param("q", "annual"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].reference", hasItems("INV-C", "INV-O")));

        mockMvc.perform(get("/api/v1/admin/invoices/search")
                        .with(user(AppUserPrincipal.from(admin)))
                        .param("q", BOOLEAN_INJECTION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    private User saveUser(String email, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode("synthetic-invoice-test"), "Test", roleName, null);
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Invoice saveInvoice(User owner, String reference, String description,
                                InvoiceStatus status, String amount) {
        Instant now = Instant.now();
        return invoiceRepository.saveAndFlush(new Invoice(UUID.randomUUID(), owner, reference, description,
                new BigDecimal(amount), status, null, null, now, now));
    }
}
