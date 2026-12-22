package com.nexaservices.ratelimit;

import com.nexaservices.config.AppProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory Bucket4j buckets for the lab's password-reset endpoints.
 *
 * <p>Keys are per client address and endpoint. State is intentionally local to
 * one backend process, which matches the single-replica Compose lab.
 */
@Component
public class InMemoryRateLimiter {

    private final AppProperties appProperties;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public InMemoryRateLimiter(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public boolean tryConsume(LimitType type, String clientKey) {
        AppProperties.RateLimit.Endpoint endpoint = endpoint(type);
        String bucketKey = type.name() + "|" + (clientKey == null ? "unknown" : clientKey);
        Bucket bucket = buckets.computeIfAbsent(bucketKey, ignored -> newBucket(endpoint));
        return bucket.tryConsume(1);
    }

    /** Test-support hook; never exposed through the API. */
    public void clear() {
        buckets.clear();
    }

    private AppProperties.RateLimit.Endpoint endpoint(LimitType type) {
        return switch (type) {
            case RESET_REQUEST -> appProperties.getRateLimit().getResetRequest();
            case RESET_CONFIRM -> appProperties.getRateLimit().getResetConfirm();
        };
    }

    private Bucket newBucket(AppProperties.RateLimit.Endpoint endpoint) {
        return Bucket.builder()
                .addLimit(Bandwidth.classic(
                        endpoint.getCapacity(),
                        Refill.intervally(endpoint.getCapacity(),
                                Duration.ofMinutes(endpoint.getRefillMinutes()))))
                .build();
    }

    public enum LimitType {
        RESET_REQUEST,
        RESET_CONFIRM
    }
}
