package com.secureid.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from secureid.bootstrap-admin.*; both values come from environment variables. */
@ConfigurationProperties(prefix = "secureid.bootstrap-admin")
public record BootstrapAdminProperties(String username, String password) {

    public boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}
