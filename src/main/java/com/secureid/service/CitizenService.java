package com.secureid.service;

import com.secureid.dto.CitizenResponse;
import com.secureid.dto.RegisterCitizenRequest;
import com.secureid.exception.DuplicateResourceException;
import com.secureid.exception.ResourceNotFoundException;
import com.secureid.model.AuditAction;
import com.secureid.model.Citizen;
import com.secureid.repository.CitizenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitizenService {

    private final CitizenRepository citizens;
    private final AuditService audit;

    public CitizenService(CitizenRepository citizens, AuditService audit) {
        this.citizens = citizens;
        this.audit = audit;
    }

    @Transactional
    public CitizenResponse register(RegisterCitizenRequest request) {
        if (citizens.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("A citizen with email " + request.email() + " already exists");
        }
        Citizen saved = citizens.save(new Citizen(request.fullName().trim(), request.dateOfBirth(),
                request.email().trim().toLowerCase()));
        audit.record(AuditAction.REGISTER_CITIZEN, "Citizen", saved.getId());
        return CitizenResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public CitizenResponse get(Long id) {
        Citizen citizen = citizens.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Citizen " + id + " not found"));
        return CitizenResponse.from(citizen);
    }
}
