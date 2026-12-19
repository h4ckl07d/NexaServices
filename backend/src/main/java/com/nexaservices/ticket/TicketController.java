package com.nexaservices.ticket;

import com.nexaservices.common.PageResponse;
import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.ticket.dto.AdminUpdateTicketRequest;
import com.nexaservices.ticket.dto.CreateTicketRequest;
import com.nexaservices.ticket.dto.PostTicketMessageRequest;
import com.nexaservices.ticket.dto.TicketDetailsResponse;
import com.nexaservices.ticket.dto.TicketMessageResponse;
import com.nexaservices.ticket.dto.TicketSummaryResponse;
import com.nexaservices.ticket.dto.UpdateTicketStatusRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1")
public class TicketController {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "updatedAt");
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping("/tickets")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<TicketSummaryResponse> createCustomerTicket(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal,
            HttpServletRequest servletRequest) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ticketService.create(principal.getId(), request, servletRequest.getRemoteAddr()));
    }

    @GetMapping("/tickets")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<TicketSummaryResponse> listCustomerTickets(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return ticketService.listCustomer(principal.getId(), PageRequest.of(page, size, DEFAULT_SORT));
    }

    @GetMapping("/tickets/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public TicketDetailsResponse getCustomerTicket(@PathVariable UUID id,
                                                    @AuthenticationPrincipal AppUserPrincipal principal) {
        return ticketService.getCustomer(id, principal.getId());
    }

    @PostMapping("/tickets/{id}/messages")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<TicketMessageResponse> addCustomerMessage(
            @PathVariable UUID id, @Valid @RequestBody PostTicketMessageRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.postCustomerMessage(
                id, principal.getId(), request, servletRequest.getRemoteAddr()));
    }

    @GetMapping("/agent/tickets")
    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    public PageResponse<TicketSummaryResponse> listAssignedTickets(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return ticketService.listAssigned(principal.getId(), PageRequest.of(page, size, DEFAULT_SORT));
    }

    @GetMapping("/agent/tickets/{id}")
    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    public TicketDetailsResponse getAssignedTicket(@PathVariable UUID id,
                                                    @AuthenticationPrincipal AppUserPrincipal principal) {
        return ticketService.getAssigned(id, principal.getId());
    }

    @PostMapping("/agent/tickets/{id}/messages")
    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    public ResponseEntity<TicketMessageResponse> addAgentMessage(
            @PathVariable UUID id, @Valid @RequestBody PostTicketMessageRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.postAgentMessage(
                id, principal.getId(), request, servletRequest.getRemoteAddr()));
    }

    @PutMapping("/agent/tickets/{id}/status")
    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    public TicketDetailsResponse updateAgentStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateTicketStatusRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return ticketService.updateAgentStatus(id, principal.getId(), request, servletRequest.getRemoteAddr());
    }

    @GetMapping("/admin/tickets")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<TicketSummaryResponse> listAllTickets(
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return ticketService.listAll(PageRequest.of(page, size, DEFAULT_SORT));
    }

    @GetMapping("/admin/tickets/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketDetailsResponse getAdminTicket(@PathVariable UUID id) {
        return ticketService.getAdmin(id);
    }

    @PutMapping("/admin/tickets/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TicketDetailsResponse updateAdminTicket(
            @PathVariable UUID id, @Valid @RequestBody AdminUpdateTicketRequest request,
            @AuthenticationPrincipal AppUserPrincipal principal, HttpServletRequest servletRequest) {
        return ticketService.updateAdmin(id, principal.getId(), request, servletRequest.getRemoteAddr());
    }
}
