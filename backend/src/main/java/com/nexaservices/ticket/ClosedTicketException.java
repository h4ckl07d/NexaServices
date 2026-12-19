package com.nexaservices.ticket;

public class ClosedTicketException extends RuntimeException {
    public ClosedTicketException() {
        super("Closed tickets cannot receive new messages");
    }
}
