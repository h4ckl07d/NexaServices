package com.nexaservices.ticket.dto;

import com.nexaservices.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(@NotNull TicketStatus status) { }
