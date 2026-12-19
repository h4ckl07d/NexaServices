package com.nexaservices.ticket;

public class InvalidTicketAssignmentException extends RuntimeException {
    public InvalidTicketAssignmentException() {
        super("Assigned user must have the SUPPORT_AGENT role");
    }
}
