package com.nexaservices.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.lang.NonNull;

import java.util.Map;

/**
 * Spring {@link Condition} that evaluates whether the current
 * {@code APP_MODE} environment value matches the mode declared in
 * {@link ConditionalOnAppMode}.
 */
public class AppModeCondition implements Condition {

    @Override
    public boolean matches(@NonNull ConditionContext context,
                           @NonNull AnnotatedTypeMetadata metadata) {
        Map<String, Object> attrs = metadata.getAnnotationAttributes(
                ConditionalOnAppMode.class.getName());
        if (attrs == null) {
            return false;
        }
        AppMode required = (AppMode) attrs.get("value");

        String raw = context.getEnvironment().getProperty("app.mode", "SECURE");
        AppMode current;
        try {
            current = AppMode.valueOf(raw.toUpperCase());
        } catch (IllegalArgumentException e) {
            current = AppMode.SECURE;
        }
        return current == required;
    }
}
