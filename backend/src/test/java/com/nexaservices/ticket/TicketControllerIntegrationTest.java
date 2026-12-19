package com.nexaservices.ticket;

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

import java.time.Instant;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class TicketControllerIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private TicketMessageRepository messageRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockitoBean private JavaMailSender mailSender;

    private User customer;
    private User secondCustomer;
    private User agent;
    private User secondAgent;
    private User admin;
    private Ticket ownedAssigned;
    private Ticket ownedUnassigned;
    private Ticket otherCustomerTicket;
    private Ticket secondAgentTicket;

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

        customer = saveUser("support-customer@example.test", "CUSTOMER");
        secondCustomer = saveUser("support-other@example.test", "CUSTOMER");
        agent = saveUser("support-agent@example.test", "SUPPORT_AGENT");
        secondAgent = saveUser("support-second-agent@example.test", "SUPPORT_AGENT");
        admin = saveUser("support-admin@example.test", "ADMIN");

        ownedAssigned = saveTicket(customer, agent, "Owned assigned ticket", TicketStatus.OPEN);
        ownedUnassigned = saveTicket(customer, null, "Owned unassigned ticket", TicketStatus.OPEN);
        otherCustomerTicket = saveTicket(secondCustomer, agent, "Other customer's ticket", TicketStatus.IN_PROGRESS);
        secondAgentTicket = saveTicket(secondCustomer, secondAgent, "Second agent ticket", TicketStatus.OPEN);
        saveMessage(ownedAssigned, customer, "I need assistance.", Instant.parse("2026-04-01T10:00:00Z"));
        saveMessage(ownedAssigned, agent, "We will take a look.", Instant.parse("2026-04-01T10:01:00Z"));
    }

    @Test
    void customerCreatesListsViewsAndMessagesOnlyOwnTickets() throws Exception {
        mockMvc.perform(post("/api/v1/tickets").with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"subject\":\"New synthetic request\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.customer.id").value(customer.getId().toString()));

        mockMvc.perform(get("/api/v1/tickets").with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
        mockMvc.perform(get("/api/v1/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()").value(2))
                .andExpect(jsonPath("$.messages[0].body").value("I need assistance."))
                .andExpect(jsonPath("$.messages[1].body").value("We will take a look."));
        mockMvc.perform(get("/api/v1/tickets/{id}", otherCustomerTicket.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/tickets/{id}/messages", otherCustomerTicket.getId())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"body\":\"unauthorized reply\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/tickets/{id}/messages", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"body\":\"  Additional details  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("Additional details"));
        assertAudit(customer, "TICKET_CREATED");
        assertAudit(customer, "TICKET_MESSAGE_ADDED");
    }

    @Test
    void agentOnlySeesAndRespondsToTicketsAssignedToThatAgent() throws Exception {
        mockMvc.perform(get("/api/v1/agent/tickets").with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/agent/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.email").value(customer.getEmail()))
                .andExpect(jsonPath("$.customer.passwordHash").doesNotExist());
        mockMvc.perform(get("/api/v1/agent/tickets/{id}", secondAgentTicket.getId())
                        .with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/agent/tickets/{id}", ownedUnassigned.getId())
                        .with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/agent/tickets/{id}/messages", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(agent))).with(csrf())
                        .contentType("application/json").content("{\"body\":\"Agent response\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").value(agent.getId().toString()));
        assertAudit(agent, "TICKET_MESSAGE_ADDED");
    }

    @Test
    void agentStatusChangesMustFollowPermittedTransitionsAndAssignment() throws Exception {
        mockMvc.perform(put("/api/v1/agent/tickets/{id}/status", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(agent))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        mockMvc.perform(put("/api/v1/agent/tickets/{id}/status", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(agent))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/agent/tickets/{id}/status", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(secondAgent))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/agent/tickets/{id}/status", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(agent))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest());
        assertAudit(agent, "TICKET_STATUS_CHANGED");
    }

    @Test
    void adminViewsAllAssignsAgentsAndPerformsPermittedAdministrativeStatusChanges() throws Exception {
        mockMvc.perform(get("/api/v1/admin/tickets").with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4));
        mockMvc.perform(get("/api/v1/admin/tickets/{id}", ownedUnassigned.getId())
                        .with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedUnassigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json")
                        .content("{\"agentId\":\"" + agent.getId() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedAgent.id").value(agent.getId().toString()));
        assertAudit(admin, "TICKET_ASSIGNED");

        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tickets/{id}/messages", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"body\":\"Should conflict\"}"))
                .andExpect(status().isConflict());
        assertAudit(admin, "TICKET_STATUS_CHANGED");
    }

    @Test
    void rejectsInvalidContentAssignmentsAndRoleBoundaries() throws Exception {
        mockMvc.perform(post("/api/v1/tickets").with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"subject\":\" \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/tickets/{id}/messages", ownedAssigned.getId())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf())
                        .contentType("application/json").content("{\"body\":\" \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedUnassigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json")
                        .content("{\"agentId\":\"" + customer.getId() + "\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/admin/tickets/{id}", ownedUnassigned.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf())
                        .contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/tickets").with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/agent/tickets").with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/tickets").with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/tickets").with(user(AppUserPrincipal.from(agent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/tickets")).andExpect(status().isUnauthorized());
    }

    private User saveUser(String email, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode("synthetic-support-test"), "Synthetic", roleName, null);
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Ticket saveTicket(User owner, User assignedAgent, String subject, TicketStatus status) {
        Instant now = Instant.parse("2026-04-01T10:00:00Z");
        Ticket ticket = new Ticket(UUID.randomUUID(), owner, subject, now);
        if (assignedAgent != null) ticket.assign(assignedAgent, now);
        if (status != TicketStatus.OPEN) ticket.updateStatus(status, now);
        return ticketRepository.saveAndFlush(ticket);
    }

    private void saveMessage(Ticket ticket, User author, String body, Instant createdAt) {
        messageRepository.saveAndFlush(new TicketMessage(UUID.randomUUID(), ticket, author, body, createdAt));
    }

    private void assertAudit(User actor, String eventType) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE actor_id = ? AND event_type = ?",
                Integer.class, actor.getId(), eventType);
        org.assertj.core.api.Assertions.assertThat(count).isGreaterThan(0);
    }
}
