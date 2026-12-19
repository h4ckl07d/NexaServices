package com.nexaservices.ticket.dto;

import com.nexaservices.ticket.Ticket;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TicketDetailsResponse(
        UUID id,
        String subject,
        com.nexaservices.ticket.TicketStatus status,
        TicketCustomerSummary customer,
        TicketAgentSummary assignedAgent,
        List<TicketMessageResponse> messages,
        Instant createdAt,
        Instant updatedAt
) {
    public static TicketDetailsResponse from(Ticket ticket, List<com.nexaservices.ticket.TicketMessage> messages) {
        return new TicketDetailsResponse(ticket.getId(), ticket.getSubject(), ticket.getStatus(),
                TicketCustomerSummary.from(ticket.getCustomer()), TicketAgentSummary.from(ticket.getAgent()),
                messages.stream().map(TicketMessageResponse::from).toList(), ticket.getCreatedAt(),
                ticket.getUpdatedAt());
    }
}
