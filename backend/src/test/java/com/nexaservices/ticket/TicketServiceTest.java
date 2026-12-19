package com.nexaservices.ticket;

import com.nexaservices.audit.AuditService;
import com.nexaservices.ticket.dto.PostTicketMessageRequest;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    @Mock private TicketRepository ticketRepository;
    @Mock private TicketMessageRepository messageRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditService auditService;

    private TicketService service;
    private User customer;
    private User agent;
    private User otherAgent;
    private Ticket assignedTicket;

    @BeforeEach
    void setUp() {
        service = new TicketService(ticketRepository, messageRepository, userRepository, auditService,
                new TicketStatusPolicy(), Clock.fixed(Instant.parse("2026-04-03T12:00:00Z"), ZoneOffset.UTC));
        customer = new User("ticket-customer@example.test", "hash", "Casey", "Customer", null);
        agent = new User("ticket-agent@example.test", "hash", "Alex", "Agent", null);
        otherAgent = new User("other-agent@example.test", "hash", "Jordan", "Agent", null);
        assignedTicket = new Ticket(UUID.randomUUID(), customer, "Service request", Instant.now());
        assignedTicket.assign(agent, Instant.now());
    }

    @Test
    void customerOwnershipIsCheckedBeforeTicketHistoryIsReturned() {
        when(ticketRepository.findById(assignedTicket.getId())).thenReturn(Optional.of(assignedTicket));
        when(messageRepository.findByTicket_IdOrderByCreatedAtAscIdAsc(assignedTicket.getId()))
                .thenReturn(java.util.List.of());

        assertThat(service.getCustomer(assignedTicket.getId(), customer.getId()).id()).isEqualTo(assignedTicket.getId());
        assertThatThrownBy(() -> service.getCustomer(assignedTicket.getId(), otherAgent.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void onlyTheAssignedAgentCanReadAndReplyToTicket() {
        when(ticketRepository.findById(assignedTicket.getId())).thenReturn(Optional.of(assignedTicket));
        when(userRepository.findById(agent.getId())).thenReturn(Optional.of(agent));
        when(messageRepository.saveAndFlush(any(TicketMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var message = service.postAgentMessage(assignedTicket.getId(), agent.getId(),
                new PostTicketMessageRequest("  We are investigating.  "), "127.0.0.1");

        assertThat(message.body()).isEqualTo("We are investigating.");
        verify(auditService).record(agent.getId(), "TICKET_MESSAGE_ADDED",
                "Added SUPPORT_AGENT message to ticket " + assignedTicket.getId(), "127.0.0.1");
        assertThatThrownBy(() -> service.getAssigned(assignedTicket.getId(), otherAgent.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void doesNotAllowMessagesOnClosedTickets() {
        assignedTicket.updateStatus(TicketStatus.CLOSED, Instant.now());
        when(ticketRepository.findById(assignedTicket.getId())).thenReturn(Optional.of(assignedTicket));

        assertThatThrownBy(() -> service.postAgentMessage(assignedTicket.getId(), agent.getId(),
                new PostTicketMessageRequest("Cannot reply"), "127.0.0.1"))
                .isInstanceOf(ClosedTicketException.class);
    }
}
