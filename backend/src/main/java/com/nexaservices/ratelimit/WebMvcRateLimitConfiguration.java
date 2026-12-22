package com.nexaservices.ratelimit;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcRateLimitConfiguration implements WebMvcConfigurer {

    private final PasswordResetRateLimitInterceptor interceptor;

    public WebMvcRateLimitConfiguration(PasswordResetRateLimitInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor)
                .addPathPatterns(
                        "/api/v1/auth/password-reset/request",
                        "/api/v1/auth/password-reset/confirm");
    }
}
