package com.nexaservices.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reads the APP_MODE environment variable and exposes it as a Spring bean.
 *
 * <p>Mode is resolved once at startup. No runtime API can change it.
 */
@Configuration
public class AppModeConfig {

    @Value("${app.mode:SECURE}")
    private String rawMode;

    @Bean
    public AppMode appMode() {
        try {
            return AppMode.valueOf(rawMode.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                "Invalid APP_MODE value: '" + rawMode + "'. "
                + "Allowed values are SECURE or VULNERABLE."
            );
        }
    }
}
