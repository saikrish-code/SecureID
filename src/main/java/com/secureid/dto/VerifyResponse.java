package com.secureid.dto;

import com.secureid.model.DocumentStatus;
import com.secureid.model.DocumentType;

/** valid=false is a normal answer (200), not an error. reason explains why; null when valid. */
public record VerifyResponse(
        String documentNumber,
        DocumentType type,
        String holder,
        DocumentStatus status,
        boolean valid,
        String reason) {
}
