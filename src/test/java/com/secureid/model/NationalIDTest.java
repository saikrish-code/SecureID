package com.secureid.model;

import com.secureid.exception.InvalidDocumentException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class NationalIDTest extends DocumentValidationTest {

    @Override
    protected IdentityDocument create(String number, String holder, LocalDate issue,
                                      LocalDate expiry, DocumentStatus status) {
        return new NationalID(number, holder, issue, expiry, status);
    }

    @Override
    protected String validNumber() {
        return "NID-1234567890";
    }

    @Override
    protected int maxValidityYears() {
        return 15;
    }

    @ParameterizedTest
    @ValueSource(strings = {"NID-123456789", "NID-12345678901", "NID1234567890", "nid-1234567890", "NID-12345X7890"})
    void nationalIdRejectsBadNumbers(String number) {
        IdentityDocument doc = create(number, "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }
}
