package com.secureid.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "citizen")
public class Citizen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // mappedBy: the foreign key lives in identity_document.citizen_id, owned by IdentityDocument.citizen
    @OneToMany(mappedBy = "citizen", cascade = CascadeType.PERSIST)
    private List<IdentityDocument> documents = new ArrayList<>();

    protected Citizen() {
        // required by JPA
    }

    public Citizen(String fullName, LocalDate dateOfBirth, String email) {
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.email = email;
        this.createdAt = Instant.now();
    }

    /** Keeps both sides of the relationship in sync. */
    public void addDocument(IdentityDocument document) {
        documents.add(document);
        document.assignTo(this);
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<IdentityDocument> getDocuments() {
        return Collections.unmodifiableList(documents);
    }
}
