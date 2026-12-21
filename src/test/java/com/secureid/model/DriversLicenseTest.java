package com.secureid.model;

import com.secureid.exception.InvalidDocumentException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DriversLicenseTest extends DocumentValidationTest {

    @Override
    protected IdentityDocument create(String number, String holder, LocalDate issue,
                                      LocalDate expiry, DocumentStatus status) {
        return new DriversLicense(number, holder, issue, expiry, status, "B");
    }

    @Override
    protected String validNumber() {
        return "DL-KA-12345678";
    }

    @Override
    protected int maxValidityYears() {
        return 20;
    }

    @ParameterizedTest
    @ValueSource(strings = {"DL-K-12345678", "DL-KAA-12345678", "DL-ka-12345678", "DL-KA-1234567",
            "DL-KA-123456789", "DL-KA12345678", "KA-12345678"})
    void licenseRejectsBadNumbers(String number) {
        IdentityDocument doc = create(number, "Test Holder", TODAY.minusYears(1), TODAY.plusYears(1), DocumentStatus.ACTIVE);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "B", "C"})
    void knownVehicleClassesAreAccepted(String vehicleClass) {
        DriversLicense doc = new DriversLicense(validNumber(), "Test Holder", TODAY.minusYears(1),
                TODAY.plusYears(1), DocumentStatus.ACTIVE, vehicleClass);
        assertDoesNotThrow(() -> doc.validate(TODAY));
    }

    @ParameterizedTest
    @ValueSource(strings = {"D", "a", "", "AB"})
    void unknownVehicleClassIsInvalid(String vehicleClass) {
        DriversLicense doc = new DriversLicense(validNumber(), "Test Holder", TODAY.minusYears(1),
                TODAY.plusYears(1), DocumentStatus.ACTIVE, vehicleClass);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }

    @Test
    void nullVehicleClassIsInvalid() {
        DriversLicense doc = new DriversLicense(validNumber(), "Test Holder", TODAY.minusYears(1),
                TODAY.plusYears(1), DocumentStatus.ACTIVE, null);
        assertThrows(InvalidDocumentException.class, () -> doc.validate(TODAY));
    }
}
