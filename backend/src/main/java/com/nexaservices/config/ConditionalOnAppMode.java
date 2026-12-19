package com.nexaservices.config;

import org.springframework.context.annotation.Conditional;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a Spring bean or configuration class as active only when the
 * application is running in the specified {@link AppMode}.
 *
 * <p>Usage:
 * <pre>
 *   {@code @ConditionalOnAppMode(AppMode.SECURE)}
 *   {@code @Service}
 *   public class SecureInvoiceService implements InvoiceService { ... }
 * </pre>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(AppModeCondition.class)
public @interface ConditionalOnAppMode {
    AppMode value();
}
