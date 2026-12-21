package com.secureid.service;

import com.secureid.dto.DocumentResponse;
import com.secureid.dto.IssueDocumentRequest;
import com.secureid.dto.VerifyResponse;
import com.secureid.exception.DocumentExpiredException;
import com.secureid.exception.DuplicateResourceException;
import com.secureid.exception.InvalidDocumentException;
import com.secureid.exception.ResourceNotFoundException;
import com.secureid.model.AuditAction;
import com.secureid.model.Citizen;
import com.secureid.model.DocumentStatus;
import com.secureid.model.DriversLicense;
import com.secureid.model.IdentityDocument;
import com.secureid.model.NationalID;
import com.secureid.model.Passport;
import com.secureid.repository.CitizenRepository;
import com.secureid.repository.IdentityDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentService {

    private static final String ENTITY = "IdentityDocument";

    private final CitizenRepository citizens;
    private final IdentityDocumentRepository documents;
    private final AuditService audit;

    public DocumentService(CitizenRepository citizens, IdentityDocumentRepository documents, AuditService audit) {
        this.citizens = citizens;
        this.documents = documents;
        this.audit = audit;
    }

    /**
     * Any exception thrown here (invalid, expired, duplicate) rolls the whole
     * transaction back, so nothing is saved and nothing is audited.
     */
    @Transactional
    public DocumentResponse issue(Long citizenId, IssueDocumentRequest request) {
        Citizen citizen = citizens.findById(citizenId)
                .orElseThrow(() -> new ResourceNotFoundException("Citizen " + citizenId + " not found"));
        if (documents.existsByDocumentNumber(request.documentNumber())) {
            throw new DuplicateResourceException("Document " + request.documentNumber() + " already exists");
        }

        String holder = citizen.getFullName();
        IdentityDocument document = switch (request.type()) {
            case PASSPORT -> new Passport(request.documentNumber(), holder,
                    request.issueDate(), request.expiryDate(), DocumentStatus.ACTIVE);
            case NATIONAL_ID -> new NationalID(request.documentNumber(), holder,
                    request.issueDate(), request.expiryDate(), DocumentStatus.ACTIVE);
            case DRIVERS_LICENSE -> new DriversLicense(request.documentNumber(), holder,
                    request.issueDate(), request.expiryDate(), DocumentStatus.ACTIVE, request.vehicleClass());
        };

        document.validate();   // polymorphism: runs the rules of whichever subclass was built
        citizen.addDocument(document);
        documents.save(document);
        audit.record(AuditAction.ISSUE_DOCUMENT, ENTITY, document.getDocumentNumber());
        return DocumentResponse.from(document);
    }

    /** Not read-only: every verification writes an audit row. */
    @Transactional
    public VerifyResponse verify(String documentNumber) {
        IdentityDocument document = find(documentNumber);
        audit.record(AuditAction.VERIFY_DOCUMENT, ENTITY, documentNumber);

        String reason = null;
        if (document.getStatus() != DocumentStatus.ACTIVE) {
            reason = "Document status is " + document.getStatus();
        } else {
            try {
                document.validate();
            } catch (DocumentExpiredException | InvalidDocumentException e) {
                reason = e.getMessage();
            }
        }
        return new VerifyResponse(document.getDocumentNumber(), document.getType(), document.getHolder(),
                document.getStatus(), reason == null, reason);
    }

    @Transactional
    public DocumentResponse revoke(String documentNumber) {
        IdentityDocument document = find(documentNumber);
        document.revoke();   // throws DocumentStateException if already revoked
        audit.record(AuditAction.REVOKE_DOCUMENT, ENTITY, documentNumber);
        return DocumentResponse.from(document);
    }

    private IdentityDocument find(String documentNumber) {
        return documents.findByDocumentNumber(documentNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Document " + documentNumber + " not found"));
    }
}
