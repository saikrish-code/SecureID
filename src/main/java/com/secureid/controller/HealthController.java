package com.secureid.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public liveness check. It deliberately does not touch the database: a sleeping Neon
 * database must not make the container look dead, and nothing internal is exposed.
 */
@RestController
@Hidden
public class HealthController {

    /** Public landing response so a browser visit to the site root is not a bare 401. */
    @GetMapping("/")
    public Map<String, String> root() {
        return Map.of(
                "name", "SecureID",
                "status", "UP",
                "health", "/health",
                "login", "POST /api/auth/login");
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
