package com.secureid.repository;

import com.secureid.model.Citizen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenRepository extends JpaRepository<Citizen, Long> {

    boolean existsByEmailIgnoreCase(String email);
}
