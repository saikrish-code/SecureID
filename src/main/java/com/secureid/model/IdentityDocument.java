package com.secureid.model;

import com.secureid.exception.DocumentExpiredException;
import com.secureid.exception.InvalidDocumentException;

import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Base type for every identity document. Abstract: you cannot write
 * {@code new IdentityDocument(...)}, only a concrete subclass.
 * Immutable: all fields are private and final, there are no setters.
 */
public abstract class IdentityDocument {

    private final String documentNumber;
    private final String holder;
    private final LocalDate issueDate;
    private final LocalDate expiryDate;
    private final DocumentStatus status;

    protected IdentityDocument(String documentNumber, String holder, LocalDate issueDate,
                               LocalDate expiryDate, DocumentStatus status) {
        this.documentNumber = documentNumber;
        this.holder = holder;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public String getHolder() {
        return holder;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    /**
     * Validates against today's date.
     *
     * @throws InvalidDocumentException if a rule is broken
     * @throws DocumentExpiredException if the document is well-formed but expired
     */
    public abstract void validate();

    /** Same as {@link #validate()} but with a fixed "today", so tests do not depend on the clock. */
    public abstract void validate(LocalDate today);

    /**
     * Rules every document type shares. Subclasses call this, passing their own
     * number format and maximum validity. Format problems are reported first;
     * expiry is checked last, so an expired but malformed document is "invalid".
     */
    protected final void validateCommonRules(LocalDate today, Pattern numberFormat,
                                             String numberHint, int maxValidityYears) {
        if (documentNumber == null || !numberFormat.matcher(documentNumber).matches()) {
            throw new InvalidDocumentException("Document number must look like " + numberHint);
        }
        if (holder == null || holder.isBlank()) {
            throw new InvalidDocumentException("Holder name must not be blank");
        }
        if (status == null) {
            throw new InvalidDocumentException("Status must not be null");
        }
        if (issueDate == null || expiryDate == null) {
            throw new InvalidDocumentException("Issue date and expiry date are required");
        }
        if (issueDate.isAfter(today)) {
            throw new InvalidDocumentException("Issue date must not be in the future");
        }
        if (!expiryDate.isAfter(issueDate)) {
            throw new InvalidDocumentException("Expiry date must be after issue date");
        }
        if (expiryDate.isAfter(issueDate.plusYears(maxValidityYears))) {
            throw new InvalidDocumentException("Validity must not exceed " + maxValidityYears + " years");
        }
        if (expiryDate.isBefore(today)) {
            throw new DocumentExpiredException(documentNumber, expiryDate);
        }
    }

    /** Two documents are equal when they are the same kind and share a document number. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        IdentityDocument other = (IdentityDocument) o;
        return Objects.equals(documentNumber, other.documentNumber);
    }

    @Override
    public int hashCode() {
        return Objects.hash(documentNumber);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[" + documentNumber + ", " + status + "]";
    }
}
