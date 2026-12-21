package com.secureid.repository;

import com.secureid.model.IdentityDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdentityDocumentRepository extends JpaRepository<IdentityDocument, Long> {

    Optional<IdentityDocument> findByDocumentNumber(String documentNumber);

    boolean existsByDocumentNumber(String documentNumber);
}
