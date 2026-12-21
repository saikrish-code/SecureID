package com.secureid.service;

import com.secureid.dto.CreateStaffRequest;
import com.secureid.dto.StaffResponse;
import com.secureid.exception.DuplicateResourceException;
import com.secureid.model.AuditAction;
import com.secureid.model.StaffRole;
import com.secureid.model.StaffUser;
import com.secureid.repository.StaffUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class StaffService {

    private static final String ENTITY = "StaffUser";

    private final StaffUserRepository staff;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public StaffService(StaffUserRepository staff, PasswordEncoder passwordEncoder, AuditService audit) {
        this.staff = staff;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    /** Called by an ADMIN through the API; the audit row names that admin. */
    @Transactional
    public StaffResponse create(CreateStaffRequest request) {
        StaffUser saved = save(request.username(), request.password(), request.role());
        audit.record(AuditAction.CREATE_STAFF, ENTITY, saved.getUsername());
        return StaffResponse.from(saved);
    }

    /** Called once at startup when no ADMIN exists; the audit actor is "system". */
    @Transactional
    public void createBootstrapAdmin(String username, String rawPassword) {
        StaffUser saved = save(username, rawPassword, StaffRole.ADMIN);
        audit.record("system", AuditAction.CREATE_STAFF, ENTITY, saved.getUsername());
    }

    @Transactional(readOnly = true)
    public boolean adminExists() {
        return staff.existsByRole(StaffRole.ADMIN);
    }

    private StaffUser save(String username, String rawPassword, StaffRole role) {
        String normalized = normalize(username);
        if (staff.existsByUsername(normalized)) {
            throw new DuplicateResourceException("Staff user " + normalized + " already exists");
        }
        return staff.save(new StaffUser(normalized, passwordEncoder.encode(rawPassword), role));
    }

    /** Usernames are case-insensitive: always stored and looked up in lower case. */
    public static String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
