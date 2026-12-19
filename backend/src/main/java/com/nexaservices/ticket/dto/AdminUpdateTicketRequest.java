package com.nexaservices.ticket.dto;

import com.nexaservices.ticket.TicketStatus;
import jakarta.validation.constraints.AssertTrue;

import java.util.UUID;

public record AdminUpdateTicketRequest(UUID agentId, TicketStatus status) {
    @AssertTrue(message = "At least one ticket field must be supplied")
    public boolean hasChanges() {
        return agentId != null || status != null;
    }
}
