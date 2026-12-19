package com.nexaservices;

import com.nexaservices.config.AppMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the application context loads successfully in SECURE mode
 * and that the AppMode bean resolves correctly.
 *
 * <p>Uses the 'test' profile which disables Flyway's database connection
 * requirement and sets safe defaults.
 */
@SpringBootTest
@ActiveProfiles("test")
class NexaServicesApplicationTests {

    @Autowired
    private AppMode appMode;

    @Test
    void contextLoads() {
        // The Spring context must load without errors
    }

    @Test
    void appModeDefaultsToSecure() {
        assertThat(appMode).isEqualTo(AppMode.SECURE);
    }
}
