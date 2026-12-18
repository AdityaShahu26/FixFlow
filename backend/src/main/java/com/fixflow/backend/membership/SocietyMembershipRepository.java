package com.fixflow.backend.membership;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SocietyMembershipRepository extends JpaRepository<SocietyMembership , Long> {

    List<SocietyMembership> findBySocietyIdAndRoleAndStatus(
            Long societyId,
            MembershipRole role,
            MembershipStatus status
    );
    @EntityGraph(attributePaths = "user")
    List<SocietyMembership> findBySocietyIdOrderByUserFullNameAsc(Long societyId);


    boolean existsByUserIdAndSocietyIdAndRoleAndStatus(
            Long userId,
            Long societyId,
            MembershipRole role,
            MembershipStatus status
    );

    @EntityGraph(attributePaths = "society")
    List<SocietyMembership> findByUserIdOrderBySocietyNameAsc(Long userId);

    Optional<SocietyMembership> findByUserIdAndSocietyId(Long userId, Long societyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from SocietyMembership m where m.id = :id and m.society.id = :societyId")
    Optional<SocietyMembership> findByIdAndSocietyIdForUpdate(
            @Param("id") Long id, @Param("societyId") Long societyId);

    Optional<SocietyMembership> findByUserIdAndSocietyIdAndStatus(
            Long userId, Long societyId, MembershipStatus status);

}

