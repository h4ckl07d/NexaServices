package com.nexaservices.invoice;

import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecureInvoiceServiceTest {
    @Mock private InvoiceRepository repository;
    private SecureInvoiceService service;
    private UUID customerId;
    private UUID anotherCustomerId;
    private Invoice invoice;

    @BeforeEach
    void setUp() {
        service = new SecureInvoiceService(repository);
        anotherCustomerId = UUID.randomUUID();
        User owner = new User("customer@example.test", "hash", "Test", "Customer", null);
        customerId = owner.getId();
        invoice = new Invoice(UUID.randomUUID(), owner, "INV-100", "Service fee", new BigDecimal("125.40"),
                InvoiceStatus.ISSUED, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31),
                Instant.parse("2026-01-01T00:00:00Z"), Instant.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void customerListIsAlwaysScopedToCustomerId() {
        var pageable = PageRequest.of(0, 10, Sort.by("createdAt").descending());
        when(repository.findByOwner_Id(customerId, pageable)).thenReturn(new PageImpl<>(List.of(invoice)));

        var result = service.list(customerId, false, null, pageable);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().getFirst().amount()).isEqualTo(new BigDecimal("125.40"));
        verify(repository).findByOwner_Id(customerId, pageable);
    }

    @Test
    void customerStatusFilterUsesOwnedQuery() {
        var pageable = PageRequest.of(0, 10);
        when(repository.findByOwner_IdAndStatus(customerId, InvoiceStatus.PAID, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        service.list(customerId, false, InvoiceStatus.PAID, pageable);

        verify(repository).findByOwner_IdAndStatus(customerId, InvoiceStatus.PAID, pageable);
    }

    @Test
    void searchUsesBoundQueryAndOwnerScope() {
        var pageable = PageRequest.of(0, 10);
        String injectionLikeText = "' OR '1'='1";
        when(repository.searchOwned(customerId, injectionLikeText, null, pageable))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        service.search(customerId, false, injectionLikeText, null, pageable);

        verify(repository).searchOwned(customerId, injectionLikeText, null, pageable);
    }

    @Test
    void adminQueriesAreGlobalAndAdminMayRetrieveAnyInvoice() {
        var pageable = PageRequest.of(0, 10);
        when(repository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(invoice)));
        when(repository.findById(invoice.getId())).thenReturn(Optional.of(invoice));

        assertThat(service.list(null, true, null, pageable).totalElements()).isEqualTo(1);
        assertThat(service.getById(invoice.getId(), null, true).id()).isEqualTo(invoice.getId());
        verify(repository).findAll(pageable);
    }

    @Test
    void customerCanRetrieveOwnInvoiceButCannotRetrieveAnotherCustomersInvoice() {
        when(repository.findById(invoice.getId())).thenReturn(Optional.of(invoice));

        assertThat(service.getById(invoice.getId(), customerId, false).id()).isEqualTo(invoice.getId());
        assertThatThrownBy(() -> service.getById(invoice.getId(), anotherCustomerId, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unknownInvoiceReturnsNotFound() {
        UUID missing = UUID.randomUUID();
        when(repository.findById(missing)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(missing, customerId, false))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
