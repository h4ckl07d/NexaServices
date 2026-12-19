package com.nexaservices.config;

/**
 * Instructor-controlled application mode.
 *
 * <p>SECURE is the default and must be used for all normal development
 * and production-like deployments.
 *
 * <p>VULNERABLE enables the four scoped training weaknesses. It must only
 * be activated through explicit instructor configuration via the APP_MODE
 * environment variable. It must never be reachable through any API endpoint
 * or student-facing interface.
 */
public enum AppMode {
    SECURE,
    VULNERABLE
}
