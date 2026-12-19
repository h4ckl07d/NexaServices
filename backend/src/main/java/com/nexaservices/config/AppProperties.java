package com.nexaservices.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Typed configuration properties for Nexa Services application settings.
 * All values are sourced from {@code application.yml} and environment variables.
 */
@Component
@ConfigurationProperties(prefix = "app")
@Validated
public class AppProperties {

    @NotBlank
    private String baseUrl;

    private Document document = new Document();
    private PasswordReset passwordReset = new PasswordReset();
    private RateLimit rateLimit = new RateLimit();
    private Cors cors = new Cors();
    private ModeConfig mode = new ModeConfig();

    // ── Getters / setters ────────────────────────────────────────────────

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public Document getDocument() { return document; }
    public void setDocument(Document document) { this.document = document; }

    public PasswordReset getPasswordReset() { return passwordReset; }
    public void setPasswordReset(PasswordReset passwordReset) { this.passwordReset = passwordReset; }

    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }

    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }

    public ModeConfig getMode() { return mode; }
    public void setMode(ModeConfig mode) { this.mode = mode; }

    // ── Nested config classes ────────────────────────────────────────────

    public static class Document {
        @NotBlank
        private String root = "/app/documents";

        public String getRoot() { return root; }
        public void setRoot(String root) { this.root = root; }
    }

    public static class PasswordReset {
        @Positive
        private int tokenExpiryMinutes = 15;

        @NotBlank
        private String fromAddress = "noreply@lab.nexaservices.internal";

        public int getTokenExpiryMinutes() { return tokenExpiryMinutes; }
        public void setTokenExpiryMinutes(int tokenExpiryMinutes) { this.tokenExpiryMinutes = tokenExpiryMinutes; }

        public String getFromAddress() { return fromAddress; }
        public void setFromAddress(String fromAddress) { this.fromAddress = fromAddress; }
    }

    public static class RateLimit {
        private Endpoint resetRequest = new Endpoint(5, 15);
        private Endpoint resetConfirm = new Endpoint(10, 60);

        public Endpoint getResetRequest() { return resetRequest; }
        public void setResetRequest(Endpoint resetRequest) { this.resetRequest = resetRequest; }

        public Endpoint getResetConfirm() { return resetConfirm; }
        public void setResetConfirm(Endpoint resetConfirm) { this.resetConfirm = resetConfirm; }

        public static class Endpoint {
            @Positive
            private int capacity;

            @Positive
            private int refillMinutes;

            public Endpoint() {}

            public Endpoint(int capacity, int refillMinutes) {
                this.capacity = capacity;
                this.refillMinutes = refillMinutes;
            }

            public int getCapacity() { return capacity; }
            public void setCapacity(int capacity) { this.capacity = capacity; }

            public int getRefillMinutes() { return refillMinutes; }
            public void setRefillMinutes(int refillMinutes) { this.refillMinutes = refillMinutes; }
        }
    }

    public static class ModeConfig {
        private boolean unsafeAbort = true;

        public boolean isUnsafeAbort() { return unsafeAbort; }
        public void setUnsafeAbort(boolean unsafeAbort) { this.unsafeAbort = unsafeAbort; }
    }

    public static class Cors {
        @NotBlank
        private String allowedOrigins = "http://localhost:5173";

        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }
}
