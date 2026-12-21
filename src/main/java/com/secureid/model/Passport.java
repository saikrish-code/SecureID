package com.secureid.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Fake format: "PP" + 7 digits, e.g. PP1234567. Valid for at most 10 years. */
@Entity
@DiscriminatorValue("PASSPORT")
public class Passport extends IdentityDocument {

    private static final Pattern FORMAT = Pattern.compile("PP\\d{7}");
    private static final int MAX_VALIDITY_YEARS = 10;

    protected Passport() {
        // required by JPA
    }

    public Passport(String documentNumber, String holder, LocalDate issueDate,
                    LocalDate expiryDate, DocumentStatus status) {
        super(documentNumber, holder, issueDate, expiryDate, status);
    }

    @Override
    public DocumentType getType() {
        return DocumentType.PASSPORT;
    }

    @Override
    public void validate() {
        validate(LocalDate.now());
    }

    @Override
    public void validate(LocalDate today) {
        validateCommonRules(today, FORMAT, "PP1234567", MAX_VALIDITY_YEARS);
    }
}
