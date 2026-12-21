package com.secureid.service;

import com.secureid.model.AuditAction;
import com.secureid.model.AuditLog;
import com.secureid.repository.AuditLogRepository;
import com.secureid.security.CurrentUserProvider;
import org.springframework.stereotype.Service;

/**
 * Writes audit rows. It joins the caller's transaction, so the audit row and the
 * change it describes are saved together or not at all.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final CurrentUserProvider currentUser;

    public AuditService(AuditLogRepository repository, CurrentUserProvider currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    public void record(AuditAction action, String entityType, Object entityId) {
        repository.save(new AuditLog(currentUser.currentUser(), action, entityType, String.valueOf(entityId)));
    }
}
