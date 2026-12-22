package com.nexaservices.invoice;

import com.nexaservices.common.PageResponse;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.invoice.dto.InvoiceResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/**
 * Shared invoice implementation retained as a non-bean base class. The lab's
 * only active {@link InvoiceService} bean is {@link VulnerableInvoiceService}.
 */
public class SecureInvoiceService implements InvoiceService {
    private final InvoiceRepository invoiceRepository;

    public SecureInvoiceService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> list(UUID callerId, boolean admin, InvoiceStatus status,
                                              Pageable pageable) {
        var page = admin
                ? (status == null ? invoiceRepository.findAll(pageable)
                                  : invoiceRepository.findAllByStatus(status, pageable))
                : (status == null ? invoiceRepository.findByOwner_Id(callerId, pageable)
                                  : invoiceRepository.findByOwner_IdAndStatus(callerId, status, pageable));
        return PageResponse.of(page.getContent().stream().map(InvoiceResponse::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> search(UUID callerId, boolean admin, String query,
                                                InvoiceStatus status, Pageable pageable) {
        var page = admin
                ? invoiceRepository.searchAll(query, status, pageable)
                : invoiceRepository.searchOwned(callerId, query, status, pageable);
        return PageResponse.of(page.getContent().stream().map(InvoiceResponse::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getById(UUID invoiceId, UUID callerId, boolean admin) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> ResourceNotFoundException.of("Invoice", invoiceId));
        if (!admin && !invoice.getOwner().getId().equals(callerId)) {
            throw new AccessDeniedException("Access denied");
        }
        return InvoiceResponse.from(invoice);
    }
}
