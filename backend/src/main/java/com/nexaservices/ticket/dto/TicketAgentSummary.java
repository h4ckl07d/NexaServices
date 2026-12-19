package com.nexaservices.ticket.dto;

import com.nexaservices.user.User;

import java.util.UUID;

public record TicketAgentSummary(UUID id, String firstName, String lastName) {
    public static TicketAgentSummary from(User user) {
        return user == null ? null : new TicketAgentSummary(user.getId(), user.getFirstName(), user.getLastName());
    }
}
