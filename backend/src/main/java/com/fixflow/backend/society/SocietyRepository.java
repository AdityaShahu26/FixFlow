package com.fixflow.backend.society;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SocietyRepository
        extends JpaRepository<Society, Long> {

    Optional<Society> findByRegistrationNumber(String registrationNumber);
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    List<Society> findTop20ByNameContainingIgnoreCaseOrderByNameAsc(String name);
}
