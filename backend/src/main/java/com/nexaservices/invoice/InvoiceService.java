package com.nexaservices.invoice;

import com.nexaservices.common.PageResponse;
import com.nexaservices.invoice.dto.InvoiceResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface InvoiceService {
    PageResponse<InvoiceResponse> list(UUID callerId, boolean admin, InvoiceStatus status, Pageable pageable);
    PageResponse<InvoiceResponse> search(UUID callerId, boolean admin, String query,
                                         InvoiceStatus status, Pageable pageable);
    InvoiceResponse getById(UUID invoiceId, UUID callerId, boolean admin);
}
