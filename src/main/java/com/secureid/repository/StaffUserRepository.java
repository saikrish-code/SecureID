package com.secureid.repository;

import com.secureid.model.StaffRole;
import com.secureid.model.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {

    Optional<StaffUser> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByRole(StaffRole role);
}
