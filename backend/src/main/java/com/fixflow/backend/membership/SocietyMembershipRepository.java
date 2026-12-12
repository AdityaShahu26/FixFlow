package com.fixflow.backend.membership;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SocietyMembershipRepository extends JpaRepository<SocietyMembership , Long> {

    List<SocietyMembership> findBySocietyIdAndRoleAndStatus(
            Long societyId,
            MembershipRole role,
            MembershipStatus status
    );

    boolean existsByUserIdAndSocietyIdAndRoleAndStatus(
            Long userId,
            Long societyId,
            MembershipRole role,
            MembershipStatus status
    );

    @EntityGraph(attributePaths = "society")
    List<SocietyMembership> findByUserIdOrderBySocietyNameAsc(Long userId);

    Optional<SocietyMembership> findByUserIdAndSocietyId(Long userId, Long societyId);

}

