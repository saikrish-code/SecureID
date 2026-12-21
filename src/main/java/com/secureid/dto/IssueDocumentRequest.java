package com.secureid.dto;

import com.secureid.model.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Format and date rules are checked by the document's own validate();
 * Bean Validation here only guards against missing or oversized input.
 * vehicleClass is only used for DRIVERS_LICENSE.
 */
public record IssueDocumentRequest(
        @NotNull DocumentType type,
        @NotBlank @Size(max = 32) String documentNumber,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate expiryDate,
        @Size(max = 1) String vehicleClass) {
}
