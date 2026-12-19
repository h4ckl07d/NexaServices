package com.nexaservices.invoice;

import com.nexaservices.common.PageResponse;
import com.nexaservices.invoice.dto.InvoiceResponse;
import com.nexaservices.security.AppUserPrincipal;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1")
public class InvoiceController {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<InvoiceResponse> listCustomerInvoices(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return invoiceService.list(principal.getId(), false, status, pageable(page, size));
    }

    @GetMapping("/invoices/search")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<InvoiceResponse> searchCustomerInvoices(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam("q") @NotBlank @Size(max = 100) String query,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return invoiceService.search(principal.getId(), false, query.trim(), status, pageable(page, size));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public InvoiceResponse getCustomerInvoice(@PathVariable UUID id,
                                               @AuthenticationPrincipal AppUserPrincipal principal) {
        return invoiceService.getById(id, principal.getId(), false);
    }

    @GetMapping("/admin/invoices")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<InvoiceResponse> listAdminInvoices(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return invoiceService.list(null, true, status, pageable(page, size));
    }

    @GetMapping("/admin/invoices/search")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<InvoiceResponse> searchAdminInvoices(
            @RequestParam("q") @NotBlank @Size(max = 100) String query,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return invoiceService.search(null, true, query.trim(), status, pageable(page, size));
    }

    @GetMapping("/admin/invoices/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public InvoiceResponse getAdminInvoice(@PathVariable UUID id) {
        return invoiceService.getById(id, null, true);
    }

    private Pageable pageable(int page, int size) {
        return PageRequest.of(page, size, DEFAULT_SORT);
    }
}
