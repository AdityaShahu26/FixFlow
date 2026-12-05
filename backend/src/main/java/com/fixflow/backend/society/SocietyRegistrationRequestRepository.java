package com.fixflow.backend.society;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

import java.util.List;


public interface SocietyRegistrationRequestRepository
        extends JpaRepository<SocietyRegistrationRequest, Long> {

    boolean existsByRequestedByIdAndStatus(Long userId, RegistrationRequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SocietyRegistrationRequest r where r.id = :id")
    Optional<SocietyRegistrationRequest> findByIdForUpdate(@Param("id") Long id);
    @EntityGraph(attributePaths = "requestedBy")
    List<SocietyRegistrationRequest> findByStatusOrderByCreatedAtAsc(RegistrationRequestStatus status);


    List<SocietyRegistrationRequest> findByRequestedByIdOrderByCreatedAtDesc(Long userId);
}