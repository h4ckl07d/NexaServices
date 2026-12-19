package com.nexaservices.invoice.dto;

import com.nexaservices.invoice.Invoice;
import com.nexaservices.invoice.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InvoiceResponse(
        UUID id,
        String reference,
        String description,
        BigDecimal amount,
        InvoiceStatus status,
        LocalDate issuedAt,
        LocalDate dueAt,
        Instant createdAt
) {
    public static InvoiceResponse from(Invoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getReference(), invoice.getDescription(),
                invoice.getAmount(), invoice.getStatus(), invoice.getIssuedAt(), invoice.getDueAt(),
                invoice.getCreatedAt());
    }
}
