package com.nexaservices.invoice;

import com.nexaservices.common.PageResponse;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.invoice.dto.InvoiceResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Active lab implementation for scenarios B and D. Only the customer invoice
 * detail and customer search paths differ from the shared base implementation;
 * admin paths, list behaviour, endpoints, and DTOs are unchanged.
 */
@Service
public class VulnerableInvoiceService extends SecureInvoiceService {
    private static final Pattern UNSAFE_QUERY = Pattern.compile(
            "(?i)(;|--|/\\*|\\*/|[\\r\\n]|\\b(select|insert|update|delete|drop|truncate|alter|create|merge|union|join)\\b)");

    private final InvoiceRepository invoiceRepository;
    private final EntityManager entityManager;

    public VulnerableInvoiceService(InvoiceRepository invoiceRepository, EntityManager entityManager) {
        super(invoiceRepository);
        this.invoiceRepository = invoiceRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceResponse getById(UUID invoiceId, UUID callerId, boolean admin) {
        if (admin) {
            return super.getById(invoiceId, callerId, true);
        }
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> ResourceNotFoundException.of("Invoice", invoiceId));
        return InvoiceResponse.from(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceResponse> search(UUID callerId, boolean admin, String query,
                                                InvoiceStatus status, Pageable pageable) {
        if (admin) {
            return super.search(callerId, true, query, status, pageable);
        }

        String unsafeQuery = requireSafeLabQuery(query);
        String condition = "(lower(i.reference) like lower('%" + unsafeQuery + "%') "
                + "or lower(coalesce(i.description, '')) like lower('%" + unsafeQuery + "%'))";
        if (status != null) {
            condition += " and i.status = :status";
        }

        TypedQuery<Invoice> resultQuery = entityManager.createQuery(
                "select i from Invoice i where " + condition + " order by i.createdAt desc, i.id desc",
                Invoice.class);
        TypedQuery<Long> countQuery = entityManager.createQuery(
                "select count(i) from Invoice i where " + condition, Long.class);
        if (status != null) {
            resultQuery.setParameter("status", status);
            countQuery.setParameter("status", status);
        }

        List<Invoice> results = resultQuery
                .setFirstResult(pageable.getPageNumber() * pageable.getPageSize())
                .setMaxResults(pageable.getPageSize())
                .getResultList();
        long total = countQuery.getSingleResult();
        return PageResponse.of(results.stream().map(InvoiceResponse::from).toList(),
                pageable.getPageNumber(), pageable.getPageSize(), total);
    }

    /** Blocks destructive or multi-statement input while leaving a bounded boolean-injection surface. */
    private String requireSafeLabQuery(String query) {
        if (query == null || query.isBlank() || UNSAFE_QUERY.matcher(query).find()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search query is invalid");
        }
        return query.trim();
    }
}
