package com.secureid.model;

import com.secureid.exception.DocumentStateException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DocumentRevokeTest {

    private Passport activePassport() {
        return new Passport("PP1234567", "Test Holder", LocalDate.of(2025, 1, 1),
                LocalDate.of(2030, 1, 1), DocumentStatus.ACTIVE);
    }

    @Test
    void revokeChangesStatusToRevoked() {
        Passport p = activePassport();
        p.revoke();
        assertEquals(DocumentStatus.REVOKED, p.getStatus());
    }

    @Test
    void revokingTwiceThrows() {
        Passport p = activePassport();
        p.revoke();
        assertThrows(DocumentStateException.class, p::revoke);
    }

    @Test
    void eachSubclassReportsItsOwnType() {
        LocalDate i = LocalDate.of(2025, 1, 1);
        LocalDate e = LocalDate.of(2030, 1, 1);
        assertEquals(DocumentType.PASSPORT, activePassport().getType());
        assertEquals(DocumentType.NATIONAL_ID, new NationalID("NID-1234567890", "T", i, e, DocumentStatus.ACTIVE).getType());
        assertEquals(DocumentType.DRIVERS_LICENSE,
                new DriversLicense("DL-KA-12345678", "T", i, e, DocumentStatus.ACTIVE, "B").getType());
    }
}
