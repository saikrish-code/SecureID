package com.secureid.dto;

import com.secureid.model.Citizen;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CitizenResponse(
        Long id,
        String fullName,
        LocalDate dateOfBirth,
        String email,
        Instant createdAt,
        List<DocumentResponse> documents) {

    /** Reads citizen.getDocuments(), so call it inside a transaction (lazy collection). */
    public static CitizenResponse from(Citizen c) {
        List<DocumentResponse> docs = c.getDocuments().stream().map(DocumentResponse::from).toList();
        return new CitizenResponse(c.getId(), c.getFullName(), c.getDateOfBirth(), c.getEmail(),
                c.getCreatedAt(), docs);
    }
}
