package com.fixflow.backend.society;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SocietyRegistrationRequestRepository
        extends JpaRepository<SocietyRegistrationRequest, Long> {

    boolean existsByRequestedByIdAndStatus(Long userId, RegistrationRequestStatus status);

    List<SocietyRegistrationRequest> findByStatusOrderByCreatedAtAsc(RegistrationRequestStatus status);
}