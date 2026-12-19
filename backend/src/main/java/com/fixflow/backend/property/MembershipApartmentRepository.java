package com.fixflow.backend.property;

import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MembershipApartmentRepository extends JpaRepository<MembershipApartment,Long> {
    List<MembershipApartment> findByMembershipIdAndValidUntilIsNull(Long membershipId);


    @Query("""
        select ma from MembershipApartment ma
        join fetch ma.membership m
        join fetch m.user
        join fetch ma.apartment a
        join fetch a.building
        where ma.societyId = :societyId
          and m.role = :role
          and m.status = :status
          and ma.validUntil is null
        order by ma.createdAt asc
        """)
    List<MembershipApartment> findOpenLinks(
            @Param("societyId") Long societyId,
            @Param("role") MembershipRole role,
            @Param("status") MembershipStatus status);


    @Query("""
        select ma from MembershipApartment ma
        join fetch ma.apartment a
        join fetch a.building b
        where ma.membershipId = :membershipId
          and ma.validUntil is null
        order by b.name asc, a.flatNumber asc
        """)
    List<MembershipApartment> findOpenLinksWithApartment(@Param("membershipId") Long membershipId);

    boolean existsByMembershipIdAndApartmentIdAndValidUntilIsNull(Long membershipId, Long apartmentId);

}
