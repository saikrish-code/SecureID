package com.secureid.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Bound from secureid.jwt.* in application.yml. Startup fails if the secret is missing or short. */
@Validated
@ConfigurationProperties(prefix = "secureid.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "JWT_SECRET must be at least 32 characters") String secret,
        @NotBlank String issuer,
        @NotNull Duration ttl) {
}
