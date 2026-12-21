package com.secureid.dto;

import com.secureid.model.StaffRole;
import com.secureid.model.StaffUser;

import java.time.Instant;

/** Deliberately has no password field, hashed or not. */
public record StaffResponse(Long id, String username, StaffRole role, boolean enabled, Instant createdAt) {

    public static StaffResponse from(StaffUser u) {
        return new StaffResponse(u.getId(), u.getUsername(), u.getRole(), u.isEnabled(), u.getCreatedAt());
    }
}
