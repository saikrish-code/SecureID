package com.secureid.service;

import com.secureid.dto.AuditLogResponse;
import com.secureid.dto.PagedResponse;
import com.secureid.model.AuditAction;
import com.secureid.model.AuditLog;
import com.secureid.repository.AuditLogRepository;
import com.secureid.security.CurrentUserProvider;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes and reads audit rows. Writes join the caller's transaction, so the audit row
 * and the change it describes are saved together or not at all.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final CurrentUserProvider currentUser;

    public AuditService(AuditLogRepository repository, CurrentUserProvider currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    /** Records the action for whoever is logged in on this request. */
    public void record(AuditAction action, String entityType, Object entityId) {
        record(currentUser.currentUser(), action, entityType, entityId);
    }

    /** Explicit actor: used at login, when the security context is not filled in yet. */
    public void record(String actor, AuditAction action, String entityType, Object entityId) {
        repository.save(new AuditLog(actor, action, entityType, String.valueOf(entityId)));
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditLogResponse> list(int page, int size) {
        // Fixed sort: clients cannot choose a sort field, so a bad value cannot cause an error.
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        return PagedResponse.from(repository.findAll(request), AuditLogResponse::from);
    }
}
