package com.secureid.model;

import com.secureid.exception.InvalidDocumentException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class PassportTest extends DocumentValidationTest {

    @Override
    protected IdentityDocument create(String number, String holder, LocalDate issue,
                                      LocalDate expiry, DocumentStatus status) {
        return new Passport(number, holder, issue, expiry, status);
    }

    @Override
    protected String validNumber() {
        return "PP1234567";
    }

    @Override
    protected int maxValidityYears() {
        return 10;
    }

    @ParameterizedTest
    @ValueSource(strings = {"PP123456", "PP12345678", "pp1234567", "PP12345A7", "XX1234567", " PP1234567"})
    void passportRejectsBadNumbers(String number) {
        IdentityDocument doc = create(number, "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }
}
