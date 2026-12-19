package com.nexaservices.ticket;

import com.nexaservices.audit.AuditService;
import com.nexaservices.common.PageResponse;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.ticket.dto.AdminUpdateTicketRequest;
import com.nexaservices.ticket.dto.CreateTicketRequest;
import com.nexaservices.ticket.dto.PostTicketMessageRequest;
import com.nexaservices.ticket.dto.TicketDetailsResponse;
import com.nexaservices.ticket.dto.TicketMessageResponse;
import com.nexaservices.ticket.dto.TicketSummaryResponse;
import com.nexaservices.ticket.dto.UpdateTicketStatusRequest;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class TicketService {
    private final TicketRepository ticketRepository;
    private final TicketMessageRepository messageRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final TicketStatusPolicy statusPolicy;
    private final Clock clock;

    public TicketService(TicketRepository ticketRepository, TicketMessageRepository messageRepository,
                         UserRepository userRepository, AuditService auditService,
                         TicketStatusPolicy statusPolicy, Clock clock) {
        this.ticketRepository = ticketRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.statusPolicy = statusPolicy;
        this.clock = clock;
    }

    @Transactional
    public TicketSummaryResponse create(UUID customerId, CreateTicketRequest request, String requestIp) {
        User customer = findUser(customerId);
        Instant now = clock.instant();
        Ticket ticket = ticketRepository.saveAndFlush(new Ticket(UUID.randomUUID(), customer,
                request.subject().trim(), now));
        auditService.record(customerId, "TICKET_CREATED", "Created ticket " + ticket.getId(), requestIp);
        return TicketSummaryResponse.from(ticket);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> listCustomer(UUID customerId, Pageable pageable) {
        return summaries(ticketRepository.findByCustomer_Id(customerId, pageable));
    }

    @Transactional(readOnly = true)
    public TicketDetailsResponse getCustomer(UUID ticketId, UUID customerId) {
        Ticket ticket = findTicket(ticketId);
        requireCustomer(ticket, customerId);
        return details(ticket);
    }

    @Transactional
    public TicketMessageResponse postCustomerMessage(UUID ticketId, UUID customerId,
                                                      PostTicketMessageRequest request, String requestIp) {
        Ticket ticket = findTicket(ticketId);
        requireCustomer(ticket, customerId);
        return addMessage(ticket, customerId, request, requestIp, "CUSTOMER");
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> listAssigned(UUID agentId, Pageable pageable) {
        return summaries(ticketRepository.findByAgent_Id(agentId, pageable));
    }

    @Transactional(readOnly = true)
    public TicketDetailsResponse getAssigned(UUID ticketId, UUID agentId) {
        Ticket ticket = findTicket(ticketId);
        requireAgent(ticket, agentId);
        return details(ticket);
    }

    @Transactional
    public TicketMessageResponse postAgentMessage(UUID ticketId, UUID agentId,
                                                  PostTicketMessageRequest request, String requestIp) {
        Ticket ticket = findTicket(ticketId);
        requireAgent(ticket, agentId);
        return addMessage(ticket, agentId, request, requestIp, "SUPPORT_AGENT");
    }

    @Transactional
    public TicketDetailsResponse updateAgentStatus(UUID ticketId, UUID agentId,
                                                   UpdateTicketStatusRequest request, String requestIp) {
        Ticket ticket = findTicket(ticketId);
        requireAgent(ticket, agentId);
        applyStatus(ticket, request.status(), false, agentId, requestIp);
        return details(ticket);
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketSummaryResponse> listAll(Pageable pageable) {
        return summaries(ticketRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public TicketDetailsResponse getAdmin(UUID ticketId) {
        return details(findTicket(ticketId));
    }

    @Transactional
    public TicketDetailsResponse updateAdmin(UUID ticketId, UUID adminId,
                                             AdminUpdateTicketRequest request, String requestIp) {
        Ticket ticket = findTicket(ticketId);
        if (request.status() != null) {
            applyStatus(ticket, request.status(), true, adminId, requestIp);
        }
        if (request.agentId() != null) {
            User agent = findUser(request.agentId());
            if (agent.getRoles().stream().noneMatch(role -> role.getName().equals("SUPPORT_AGENT"))) {
                throw new InvalidTicketAssignmentException();
            }
            UUID previousAgent = ticket.getAgent() == null ? null : ticket.getAgent().getId();
            if (!agent.getId().equals(previousAgent)) {
                ticket.assign(agent, clock.instant());
                auditService.record(adminId, "TICKET_ASSIGNED",
                        "Assigned ticket " + ticketId + " to agent " + agent.getId(), requestIp);
            }
        }
        return details(ticket);
    }

    private TicketMessageResponse addMessage(Ticket ticket, UUID authorId, PostTicketMessageRequest request,
                                              String requestIp, String authorRole) {
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ClosedTicketException();
        }
        User author = findUser(authorId);
        TicketMessage message = messageRepository.saveAndFlush(new TicketMessage(UUID.randomUUID(), ticket,
                author, request.body().trim(), clock.instant()));
        auditService.record(authorId, "TICKET_MESSAGE_ADDED",
                "Added " + authorRole + " message to ticket " + ticket.getId(), requestIp);
        return TicketMessageResponse.from(message);
    }

    private void applyStatus(Ticket ticket, TicketStatus requested, boolean admin,
                             UUID actorId, String requestIp) {
        TicketStatus previous = ticket.getStatus();
        if (!statusPolicy.permits(previous, requested, admin)) {
            throw new InvalidTicketStatusTransitionException();
        }
        if (previous != requested) {
            ticket.updateStatus(requested, clock.instant());
            auditService.record(actorId, "TICKET_STATUS_CHANGED",
                    "Changed ticket " + ticket.getId() + " from " + previous + " to " + requested, requestIp);
        }
    }

    private TicketDetailsResponse details(Ticket ticket) {
        return TicketDetailsResponse.from(ticket,
                messageRepository.findByTicket_IdOrderByCreatedAtAscIdAsc(ticket.getId()));
    }

    private PageResponse<TicketSummaryResponse> summaries(org.springframework.data.domain.Page<Ticket> page) {
        return PageResponse.of(page.getContent().stream().map(TicketSummaryResponse::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    private Ticket findTicket(UUID id) {
        return ticketRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Ticket", id));
    }

    private User findUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("User", id));
    }

    private void requireCustomer(Ticket ticket, UUID customerId) {
        if (!ticket.getCustomer().getId().equals(customerId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireAgent(Ticket ticket, UUID agentId) {
        if (ticket.getAgent() == null || !ticket.getAgent().getId().equals(agentId)) {
            throw new AccessDeniedException("Access denied");
        }
    }
}
