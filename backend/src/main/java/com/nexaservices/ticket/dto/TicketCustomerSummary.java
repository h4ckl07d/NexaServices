package com.nexaservices.ticket.dto;

import com.nexaservices.user.User;

import java.util.UUID;

public record TicketCustomerSummary(UUID id, String firstName, String lastName, String email) {
    public static TicketCustomerSummary from(User user) {
        return new TicketCustomerSummary(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail());
    }
}
