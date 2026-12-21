package com.secureid.security;

import com.secureid.service.StaffService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Creates the first ADMIN from environment variables when the database has none.
 * It never changes an existing account, so it cannot be used to reset a password.
 */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final BootstrapAdminProperties properties;
    private final StaffService staffService;

    public AdminBootstrap(BootstrapAdminProperties properties, StaffService staffService) {
        this.properties = properties;
        this.staffService = staffService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (staffService.adminExists()) {
            return;
        }
        if (!properties.isConfigured()) {
            log.warn("No ADMIN exists and SECUREID_ADMIN_USERNAME / SECUREID_ADMIN_PASSWORD are not set: nobody can log in.");
            return;
        }
        String password = properties.password();
        if (password.length() < 12 || password.length() > 72) {
            // Fail fast with a clear message; never print the password itself.
            throw new IllegalStateException("SECUREID_ADMIN_PASSWORD must be 12 to 72 characters long");
        }
        try {
            staffService.createBootstrapAdmin(properties.username(), password);
            log.info("Created first ADMIN '{}'. Remove SECUREID_ADMIN_PASSWORD from the environment now.",
                    properties.username().trim().toLowerCase());
        } catch (DataIntegrityViolationException e) {
            log.info("ADMIN was created by another instance at the same time; nothing to do.");
        }
    }
}
