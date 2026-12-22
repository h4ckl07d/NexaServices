package com.nexaservices.config;

import com.nexaservices.auth.PasswordResetService;
import com.nexaservices.auth.VulnerablePasswordResetService;
import com.nexaservices.document.DocumentService;
import com.nexaservices.document.VulnerableDocumentService;
import com.nexaservices.invoice.InvoiceService;
import com.nexaservices.invoice.VulnerableInvoiceService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class VulnerableStrategySelectionTest {

    @Autowired private ApplicationContext context;

    @Test
    void onlyVulnerableStrategiesAreActive() {
        assertThat(context.getBeansOfType(DocumentService.class).values())
                .singleElement().isInstanceOf(VulnerableDocumentService.class);
        assertThat(context.getBeansOfType(InvoiceService.class).values())
                .singleElement().isInstanceOf(VulnerableInvoiceService.class);
        assertThat(context.getBeansOfType(PasswordResetService.class).values())
                .singleElement().isInstanceOf(VulnerablePasswordResetService.class);
    }
}
