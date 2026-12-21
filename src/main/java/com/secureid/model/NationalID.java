package com.secureid.model;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Fake format: "NID-" + 10 digits, e.g. NID-1234567890. Valid for at most 15 years. */
public class NationalID extends IdentityDocument {

    private static final Pattern FORMAT = Pattern.compile("NID-\\d{10}");
    private static final int MAX_VALIDITY_YEARS = 15;

    public NationalID(String documentNumber, String holder, LocalDate issueDate,
                      LocalDate expiryDate, DocumentStatus status) {
        super(documentNumber, holder, issueDate, expiryDate, status);
    }

    @Override
    public void validate() {
        validate(LocalDate.now());
    }

    @Override
    public void validate(LocalDate today) {
        validateCommonRules(today, FORMAT, "NID-1234567890", MAX_VALIDITY_YEARS);
    }
}
