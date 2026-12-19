package com.nexaservices.exception;

/**
 * Thrown when a rate-limited endpoint rejects a request because the
 * caller's token bucket is exhausted. Translated to HTTP 429 by
 * {@link GlobalExceptionHandler}.
 */
public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException() {
        super("Rate limit exceeded");
    }
}
