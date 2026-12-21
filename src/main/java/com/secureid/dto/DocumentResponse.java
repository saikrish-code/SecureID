package com.secureid.dto;

import com.secureid.model.DocumentStatus;
import com.secureid.model.DocumentType;
import com.secureid.model.DriversLicense;
import com.secureid.model.IdentityDocument;

import java.time.LocalDate;

public record DocumentResponse(
        String documentNumber,
        DocumentType type,
        String holder,
        LocalDate issueDate,
        LocalDate expiryDate,
        DocumentStatus status,
        String vehicleClass) {

    public static DocumentResponse from(IdentityDocument doc) {
        String vehicleClass = doc instanceof DriversLicense dl ? dl.getVehicleClass() : null;
        return new DocumentResponse(doc.getDocumentNumber(), doc.getType(), doc.getHolder(),
                doc.getIssueDate(), doc.getExpiryDate(), doc.getStatus(), vehicleClass);
    }
}
