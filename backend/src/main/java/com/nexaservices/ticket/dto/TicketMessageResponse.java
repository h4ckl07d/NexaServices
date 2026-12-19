package com.nexaservices.ticket.dto;

import com.nexaservices.ticket.TicketMessage;

import java.time.Instant;
import java.util.UUID;

public record TicketMessageResponse(
        UUID id,
        UUID authorId,
        String authorName,
        String body,
        Instant createdAt
) {
    public static TicketMessageResponse from(TicketMessage message) {
        var author = message.getAuthor();
        return new TicketMessageResponse(message.getId(), author.getId(),
                author.getFirstName() + " " + author.getLastName(), message.getBody(), message.getCreatedAt());
    }
}
