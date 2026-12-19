package com.nexaservices.common;

import com.nexaservices.config.AppMode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Minimal public health check endpoint.
 * Does not disclose the application mode or any sensitive information.
 */
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    // Injected to verify the AppMode bean wires up correctly,
    // but NOT returned in the response.
    private final AppMode appMode;

    public HealthController(AppMode appMode) {
        this.appMode = appMode;
    }

    /**
     * Returns a simple status object. The active mode is intentionally
     * not included — it must never be disclosed to students.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}
