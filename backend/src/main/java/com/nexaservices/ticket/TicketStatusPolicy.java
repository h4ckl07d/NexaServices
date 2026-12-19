package com.nexaservices.ticket;

import org.springframework.stereotype.Component;

@Component
public class TicketStatusPolicy {
    public boolean permits(TicketStatus current, TicketStatus requested, boolean admin) {
        if (current == requested) return true;
        return switch (current) {
            case OPEN -> requested == TicketStatus.IN_PROGRESS;
            case IN_PROGRESS -> requested == TicketStatus.RESOLVED;
            case RESOLVED -> requested == TicketStatus.IN_PROGRESS
                    || (admin && requested == TicketStatus.CLOSED);
            case CLOSED -> false;
        };
    }
}
