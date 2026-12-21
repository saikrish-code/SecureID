package com.secureid.model;

import com.secureid.exception.DocumentExpiredException;
import com.secureid.exception.DocumentStateException;
import com.secureid.exception.InvalidDocumentException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Base type for every identity document. Abstract: you cannot write
 * {@code new IdentityDocument(...)}, only a concrete subclass.
 *
 * Fields are private with getters and no public setters. They are not {@code final}
 * only because JPA must fill them when loading from the database; the only way to
 * change state from outside is a domain method such as {@link #revoke()}.
 */
@Entity
@Table(name = "identity_document")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "document_type", discriminatorType = DiscriminatorType.STRING)
public abstract class IdentityDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_number", nullable = false, unique = true, length = 32)
    private String documentNumber;

    @Column(nullable = false, length = 100)
    private String holder;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false)
    private Citizen citizen;

    protected IdentityDocument() {
        // required by JPA
    }

    protected IdentityDocument(String documentNumber, String holder, LocalDate issueDate,
                               LocalDate expiryDate, DocumentStatus status) {
        this.documentNumber = documentNumber;
        this.holder = holder;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.status = status;
    }

    public Long getId() {
        return id;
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

    public Citizen getCitizen() {
        return citizen;
    }

    /** Which kind of document this is. Each subclass answers for itself (polymorphism). */
    public abstract DocumentType getType();

    /** Package-private: only {@link Citizen#addDocument} may link a document to its owner. */
    void assignTo(Citizen citizen) {
        this.citizen = citizen;
    }

    /**
     * Marks the document revoked.
     *
     * @throws DocumentStateException if it is already revoked
     */
    public void revoke() {
        if (status == DocumentStatus.REVOKED) {
            throw new DocumentStateException("Document " + documentNumber + " is already revoked");
        }
        this.status = DocumentStatus.REVOKED;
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
