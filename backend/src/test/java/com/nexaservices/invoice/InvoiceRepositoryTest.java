package com.nexaservices.invoice;

import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class InvoiceRepositoryTest {
    @Autowired private InvoiceRepository invoices;
    @Autowired private UserRepository users;
    private User first;
    private User second;

    @BeforeEach
    void setUp() {
        invoices.deleteAll();
        users.deleteAll();
        first = users.saveAndFlush(new User("repo-one@example.test", "hash", "First", "User", null));
        second = users.saveAndFlush(new User("repo-two@example.test", "hash", "Second", "User", null));
        save(first, "INV-ALPHA", "Annual maintenance", InvoiceStatus.ISSUED, "100.25");
        save(first, "INV-BETA", "Consulting", InvoiceStatus.PAID, "200.00");
        save(second, "INV-GAMMA", "Annual maintenance", InvoiceStatus.ISSUED, "300.00");
    }

    @Test
    void ownedStatusAndSearchQueriesNeverCrossOwnerBoundary() {
        var page = PageRequest.of(0, 10);

        assertThat(invoices.findByOwner_Id(first.getId(), page).getContent())
                .extracting(Invoice::getReference).containsExactlyInAnyOrder("INV-ALPHA", "INV-BETA");
        assertThat(invoices.findByOwner_IdAndStatus(first.getId(), InvoiceStatus.ISSUED, page)
                .getContent()).extracting(Invoice::getReference).containsExactly("INV-ALPHA");
        assertThat(invoices.searchOwned(first.getId(), "annual", null, page).getContent())
                .extracting(Invoice::getReference).containsExactly("INV-ALPHA");
    }

    @Test
    void parameterizedInjectionTextDoesNotExpandTheOwnerScope() {
        var result = invoices.searchOwned(first.getId(), "' OR '1'='1", null, PageRequest.of(0, 10));
        assertThat(result.getContent()).isEmpty();
    }

    @Test
    void adminSearchCanFindInvoicesAcrossCustomersAndAmountsRemainDecimal() {
        var result = invoices.searchAll("annual", InvoiceStatus.ISSUED, PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).extracting(Invoice::getAmount)
                .contains(new BigDecimal("100.25"), new BigDecimal("300.00"));
    }

    private void save(User owner, String reference, String description, InvoiceStatus status, String amount) {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        invoices.saveAndFlush(new Invoice(UUID.randomUUID(), owner, reference, description,
                new BigDecimal(amount), status, null, null, now, now));
    }
}
