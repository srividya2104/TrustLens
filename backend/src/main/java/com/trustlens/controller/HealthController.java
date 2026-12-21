package com.trustlens.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Simple health-check controller used in Phase 1 to verify
 * that the React frontend can communicate with the Spring Boot backend.
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    @GetMapping("/health")
    public Map<String, Object> checkHealth() {
        return Map.of(
                "status", "UP",
                "application", "TrustLens Backend",
                "phase", "Phase 1 - Setup Complete",
                "timestamp", LocalDateTime.now().toString()
        );
    }
}
