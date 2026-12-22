package com.nexaservices.ratelimit;

import com.nexaservices.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class PasswordResetRateLimitInterceptor implements HandlerInterceptor {

    private static final String CONFIRM_PATH = "/api/v1/auth/password-reset/confirm";

    private final InMemoryRateLimiter rateLimiter;

    public PasswordResetRateLimitInterceptor(InMemoryRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        InMemoryRateLimiter.LimitType type = CONFIRM_PATH.equals(request.getRequestURI())
                ? InMemoryRateLimiter.LimitType.RESET_CONFIRM
                : InMemoryRateLimiter.LimitType.RESET_REQUEST;
        if (!rateLimiter.tryConsume(type, clientKey(request))) {
            throw new RateLimitExceededException();
        }
        return true;
    }

    private String clientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",", 2)[0].trim();
        }
        String remoteAddress = request.getRemoteAddr();
        return remoteAddress == null ? "unknown" : remoteAddress;
    }
}
