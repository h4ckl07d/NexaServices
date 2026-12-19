package com.nexaservices.ticket;

public class InvalidTicketStatusTransitionException extends RuntimeException {
    public InvalidTicketStatusTransitionException() {
        super("Ticket status transition is not permitted");
    }
}
