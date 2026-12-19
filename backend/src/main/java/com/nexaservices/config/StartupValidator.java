package com.nexaservices.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

/**
 * Validates the deployment configuration at startup.
 *
 * <p>When VULNERABLE mode is active it logs a prominent warning and, if
 * {@code app.mode.unsafe-abort} is true, refuses to start if the server is
 * bound to a non-loopback address (which could expose the vulnerable
 * implementation to unintended networks).
 *
 * <p>The active mode is always written to INFO logs. It is never disclosed
 * in HTTP responses or the student-facing UI.
 */
@Component
public class StartupValidator implements ApplicationListener<ApplicationStartedEvent> {

    private static final Logger log = LoggerFactory.getLogger(StartupValidator.class);

    private final AppMode appMode;
    private final AppProperties appProperties;

    @Value("${server.address:127.0.0.1}")
    private String serverAddress;

    public StartupValidator(AppMode appMode, AppProperties appProperties) {
        this.appMode = appMode;
        this.appProperties = appProperties;
    }

    @Override
    public void onApplicationEvent(@NonNull ApplicationStartedEvent event) {
        switch (appMode) {
            case SECURE -> log.info("=== Nexa Services starting in SECURE mode ===");
            case VULNERABLE -> handleVulnerableMode();
        }
    }

    private void handleVulnerableMode() {
        log.warn("=================================================================");
        log.warn("  APPLICATION IS RUNNING IN VULNERABLE MODE");
        log.warn("  FOR AUTHORIZED CYBERSECURITY TRAINING USE ONLY");
        log.warn("  DO NOT EXPOSE THIS INSTANCE TO UNTRUSTED NETWORKS");
        log.warn("=================================================================");

        if (appProperties.getMode().isUnsafeAbort() && isPublicAddress(serverAddress)) {
            log.error(
                "STARTUP ABORTED: VULNERABLE mode is active but server.address='{}' "
                + "is not a loopback address. This would expose vulnerable endpoints "
                + "to the network. Set APP_MODE=SECURE or bind only to 127.0.0.1, "
                + "or set APP_MODE_UNSAFE_ABORT=false to override (not recommended).",
                serverAddress
            );
            // Force exit — do not let the vulnerable app serve traffic on a public interface
            System.exit(1);
        }
    }

    /**
     * Returns true if the address is not a loopback address.
     * A null or empty address is treated as 0.0.0.0 (all interfaces).
     */
    private boolean isPublicAddress(String address) {
        if (address == null || address.isBlank()) {
            return true;
        }
        return !address.equals("127.0.0.1") && !address.equalsIgnoreCase("localhost");
    }
}
