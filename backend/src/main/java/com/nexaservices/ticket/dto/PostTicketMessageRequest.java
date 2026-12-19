package com.nexaservices.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PostTicketMessageRequest(
        @NotBlank @Size(max = 5000) String body
) { }
