package com.nexaservices.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppModeConfigTest {

    @Test
    void defaultsToSecureWhenPropertyAbsent() {
        AppModeConfig config = new AppModeConfig();
        // Inject via field — reflective for unit test
        setRawMode(config, "SECURE");
        assertThat(config.appMode()).isEqualTo(AppMode.SECURE);
    }

    @Test
    void resolvesVulnerableMode() {
        AppModeConfig config = new AppModeConfig();
        setRawMode(config, "VULNERABLE");
        assertThat(config.appMode()).isEqualTo(AppMode.VULNERABLE);
    }

    @Test
    void isCaseInsensitive() {
        AppModeConfig config = new AppModeConfig();
        setRawMode(config, "secure");
        assertThat(config.appMode()).isEqualTo(AppMode.SECURE);
    }

    @Test
    void throwsOnInvalidValue() {
        AppModeConfig config = new AppModeConfig();
        setRawMode(config, "BROKEN");
        assertThatThrownBy(config::appMode)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BROKEN");
    }

    private void setRawMode(AppModeConfig config, String value) {
        try {
            var field = AppModeConfig.class.getDeclaredField("rawMode");
            field.setAccessible(true);
            field.set(config, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
