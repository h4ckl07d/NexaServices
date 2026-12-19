package com.nexaservices.ticket.dto;

import com.nexaservices.ticket.Ticket;
import com.nexaservices.ticket.TicketStatus;

import java.time.Instant;
import java.util.UUID;

public record TicketSummaryResponse(
        UUID id,
        String subject,
        TicketStatus status,
        TicketCustomerSummary customer,
        TicketAgentSummary assignedAgent,
        Instant createdAt,
        Instant updatedAt
) {
    public static TicketSummaryResponse from(Ticket ticket) {
        return new TicketSummaryResponse(ticket.getId(), ticket.getSubject(), ticket.getStatus(),
                TicketCustomerSummary.from(ticket.getCustomer()), TicketAgentSummary.from(ticket.getAgent()),
                ticket.getCreatedAt(), ticket.getUpdatedAt());
    }
}
