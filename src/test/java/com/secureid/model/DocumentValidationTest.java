package com.secureid.model;

import com.secureid.exception.DocumentExpiredException;
import com.secureid.exception.InvalidDocumentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Rules shared by every document type. Each subclass test supplies its own
 * factory and number format; the tests below then run once per type.
 */
abstract class DocumentValidationTest {

    protected static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    /** Build a document of the type under test. */
    protected abstract IdentityDocument create(String number, String holder, LocalDate issue,
                                               LocalDate expiry, DocumentStatus status);

    protected abstract String validNumber();

    protected abstract int maxValidityYears();

    /** Valid document with one field overridden by the caller via the full factory. */
    protected IdentityDocument valid() {
        return create(validNumber(), "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
    }

    @Test
    void validDocumentPasses() {
        assertDoesNotThrow(() -> valid().validate(TODAY));
    }

    @Test
    void validateWithoutArgumentUsesRealClock() {
        LocalDate now = LocalDate.now();
        IdentityDocument doc = create(validNumber(), "Test Holder", now.minusDays(1), now.plusYears(1), DocumentStatus.ACTIVE);
        assertDoesNotThrow(() -> doc.validate());
    }

    @Test
    void nullNumberIsInvalid() {
        IdentityDocument doc = create(null, "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void numberWithWrongFormatIsInvalid() {
        IdentityDocument doc = create("WRONG-1", "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankHolderIsInvalid(String holder) {
        IdentityDocument doc = create(validNumber(), holder, TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void nullHolderIsInvalid() {
        IdentityDocument doc = create(validNumber(), null, TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void nullStatusIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), null);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void nullIssueDateIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", null, TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void nullExpiryDateIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusYears(1), null, DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void issueDateInFutureIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.plusDays(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void issueDateTodayIsAllowed() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY, TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertDoesNotThrow(() -> doc.validate(TODAY));
    }

    @Test
    void expiryEqualToIssueIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusDays(5), TODAY.minusDays(5), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void expiryBeforeIssueIsInvalid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusDays(1), TODAY.minusDays(10), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void validityExactlyAtMaximumIsAllowed() {
        LocalDate issue = TODAY.minusDays(1);
        IdentityDocument doc = create(validNumber(), "Test Holder", issue, issue.plusYears(maxValidityYears()), DocumentStatus.ACTIVE);
        assertDoesNotThrow(() -> doc.validate(TODAY));
    }

    @Test
    void validityOneDayOverMaximumIsInvalid() {
        LocalDate issue = TODAY.minusDays(1);
        IdentityDocument doc = create(validNumber(), "Test Holder", issue, issue.plusYears(maxValidityYears()).plusDays(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void expiredDocumentThrowsDocumentExpiredException() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusYears(3), TODAY.minusDays(1), DocumentStatus.ACTIVE);
        DocumentExpiredException ex = assertThrows(DocumentExpiredException.class, () -> doc.validate(TODAY));
        org.junit.jupiter.api.Assertions.assertEquals(validNumber(), ex.getDocumentNumber());
        org.junit.jupiter.api.Assertions.assertEquals(TODAY.minusDays(1), ex.getExpiryDate());
    }

    @Test
    void documentExpiringTodayIsStillValid() {
        IdentityDocument doc = create(validNumber(), "Test Holder", TODAY.minusYears(1), TODAY, DocumentStatus.ACTIVE);
        assertDoesNotThrow(() -> doc.validate(TODAY));
    }

    @Test
    void malformedAndExpiredReportsInvalidFirst() {
        IdentityDocument doc = create("BAD", "Test Holder", TODAY.minusYears(3), TODAY.minusDays(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }
}
