package com.secureid.dto;

import com.secureid.model.AuditAction;
import com.secureid.model.AuditLog;

import java.time.Instant;

public record AuditLogResponse(Long id, String actor, AuditAction action, String entityType,
                               String entityId, Instant createdAt) {

    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(a.getId(), a.getActor(), a.getAction(), a.getEntityType(),
                a.getEntityId(), a.getCreatedAt());
    }
}
