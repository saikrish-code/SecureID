package com.secureid.exception;

import java.time.LocalDate;

/** Thrown when a document is well-formed but its expiry date has passed. */
public class DocumentExpiredException extends RuntimeException {

    private final String documentNumber;
    private final LocalDate expiryDate;

    public DocumentExpiredException(String documentNumber, LocalDate expiryDate) {
        super("Document " + documentNumber + " expired on " + expiryDate);
        this.documentNumber = documentNumber;
        this.expiryDate = expiryDate;
    }

    public String getDocumentNumber() {
        return documentNumber;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }
}
