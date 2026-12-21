package com.secureid.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdentityDocumentEqualsTest {

    private static final LocalDate ISSUE = LocalDate.of(2025, 1, 1);
    private static final LocalDate EXPIRY = LocalDate.of(2030, 1, 1);

    private static Passport passport(String number, String holder) {
        return new Passport(number, holder, ISSUE, EXPIRY, DocumentStatus.ACTIVE);
    }

    @Test
    void sameNumberDifferentObjectsAreEqualButNotIdentical() {
        Passport a = passport("PP1234567", "Alice Example");
        Passport b = passport("PP1234567", "Bob Example");

        assertNotSame(a, b);     // == : two separate objects in memory
        assertFalse(a == b);
        assertEquals(a, b);      // equals(): same document number
    }

    @Test
    void equalIgnoresOtherFields() {
        Passport a = new Passport("PP1234567", "Alice Example", ISSUE, EXPIRY, DocumentStatus.ACTIVE);
        Passport b = new Passport("PP1234567", "Someone Else", ISSUE.plusDays(3), EXPIRY.plusDays(3), DocumentStatus.REVOKED);
        assertEquals(a, b);
    }

    @Test
    void differentNumbersAreNotEqual() {
        assertNotEquals(passport("PP1234567", "Alice Example"), passport("PP7654321", "Alice Example"));
    }

    @Test
    void equalsIsReflexive() {
        Passport a = passport("PP1234567", "Alice Example");
        assertSame(a, a);
        assertEquals(a, a);
    }

    @Test
    void equalsIsSymmetricAndTransitive() {
        Passport a = passport("PP1234567", "A");
        Passport b = passport("PP1234567", "B");
        Passport c = passport("PP1234567", "C");
        assertTrue(a.equals(b) && b.equals(a));
        assertTrue(a.equals(b) && b.equals(c) && a.equals(c));
    }

    @Test
    void equalsFalseForNullAndOtherTypes() {
        Passport a = passport("PP1234567", "Alice Example");
        assertFalse(a.equals(null));
        assertFalse(a.equals("PP1234567"));
    }

    @Test
    void differentDocumentTypesWithSameNumberAreNotEqual() {
        Passport p = passport("SAME-1", "Alice Example");
        NationalID n = new NationalID("SAME-1", "Alice Example", ISSUE, EXPIRY, DocumentStatus.ACTIVE);
        assertNotEquals(p, n);
    }

    @Test
    void equalObjectsHaveEqualHashCodes() {
        assertEquals(passport("PP1234567", "A").hashCode(), passport("PP1234567", "B").hashCode());
    }

    @Test
    void hashCodeIsStableAcrossCalls() {
        Passport a = passport("PP1234567", "A");
        assertEquals(a.hashCode(), a.hashCode());
    }

    @Test
    void nullDocumentNumbersAreEqualAndDoNotCrash() {
        assertEquals(passport(null, "A"), passport(null, "B"));
        assertEquals(passport(null, "A").hashCode(), passport(null, "B").hashCode());
    }

    @Test
    void hashSetTreatsSameNumberAsOneEntry() {
        Set<IdentityDocument> set = new HashSet<>();
        set.add(passport("PP1234567", "Alice Example"));
        set.add(passport("PP1234567", "Bob Example"));
        set.add(passport("PP7654321", "Carol Example"));
        assertEquals(2, set.size());
        assertTrue(set.contains(passport("PP7654321", "Anyone")));
    }
}
