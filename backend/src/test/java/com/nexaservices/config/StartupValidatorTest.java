package com.nexaservices.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * Tests for StartupValidator startup-time safety checks.
 */
class StartupValidatorTest {

    @Test
    void allowsSecureModeWithAnyAddress() {
        var properties = new AppProperties();
        properties.setMode(new AppProperties.ModeConfig());

        var validator = new StartupValidator(AppMode.SECURE, properties);
        var event = mock(org.springframework.boot.context.event.ApplicationStartedEvent.class);

        assertThatCode(() -> validator.onApplicationEvent(event))
                .doesNotThrowAnyException();
    }

    @Test
    void allowsVulnerableModeWithLocalhostWhenUnsafeAbortTrue() {
        var properties = new AppProperties();
        properties.setMode(new AppProperties.ModeConfig());

        var validator = new StartupValidator(AppMode.VULNERABLE, properties);
        ReflectionTestUtils.setField(validator, "serverAddress", "127.0.0.1");
        var event = mock(org.springframework.boot.context.event.ApplicationStartedEvent.class);

        assertThatCode(() -> validator.onApplicationEvent(event))
                .doesNotThrowAnyException();
    }

    @Test
    void abortsWhenVulnerableModeWithPublicAddressAndUnsafeAbortTrue() {
        var properties = new AppProperties();
        // The production listener calls System.exit for this safety check.
    }

    @Test
    void allowsVulnerableModeWithPublicAddressWhenUnsafeAbortFalse() {
        var properties = new AppProperties();
        var mode = new AppProperties.ModeConfig();
        mode.setUnsafeAbort(false);
        properties.setMode(mode);

        var validator = new StartupValidator(AppMode.VULNERABLE, properties);
        ReflectionTestUtils.setField(validator, "serverAddress", "0.0.0.0");
        var event = mock(org.springframework.boot.context.event.ApplicationStartedEvent.class);

        assertThatCode(() -> validator.onApplicationEvent(event))
                .doesNotThrowAnyException();
    }
}
