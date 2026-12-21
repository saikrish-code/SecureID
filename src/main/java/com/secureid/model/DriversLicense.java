package com.secureid.model;

import com.secureid.exception.InvalidDocumentException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

import java.time.LocalDate;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Fake format: "DL-" + 2 capital letters + "-" + 8 digits, e.g. DL-KA-12345678.
 * Valid for at most 20 years. Extra rule: vehicle class must be A, B or C.
 */
@Entity
@DiscriminatorValue("DRIVERS_LICENSE")
public class DriversLicense extends IdentityDocument {

    private static final Pattern FORMAT = Pattern.compile("DL-[A-Z]{2}-\\d{8}");
    private static final int MAX_VALIDITY_YEARS = 20;
    private static final Set<String> VEHICLE_CLASSES = Set.of("A", "B", "C");

    // Single table: this column is NULL for passports and national IDs.
    @Column(name = "vehicle_class", length = 1)
    private String vehicleClass;

    protected DriversLicense() {
        // required by JPA
    }

    public DriversLicense(String documentNumber, String holder, LocalDate issueDate,
                          LocalDate expiryDate, DocumentStatus status, String vehicleClass) {
        super(documentNumber, holder, issueDate, expiryDate, status);
        this.vehicleClass = vehicleClass;
    }

    public String getVehicleClass() {
        return vehicleClass;
    }

    @Override
    public DocumentType getType() {
        return DocumentType.DRIVERS_LICENSE;
    }

    @Override
    public void validate() {
        validate(LocalDate.now());
    }

    @Override
    public void validate(LocalDate today) {
        if (vehicleClass == null || !VEHICLE_CLASSES.contains(vehicleClass)) {
            throw new InvalidDocumentException("Vehicle class must be one of " + VEHICLE_CLASSES);
        }
        validateCommonRules(today, FORMAT, "DL-KA-12345678", MAX_VALIDITY_YEARS);
    }
}
