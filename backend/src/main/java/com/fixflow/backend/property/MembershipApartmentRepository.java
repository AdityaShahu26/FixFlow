package com.fixflow.backend.property;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MembershipApartmentRepository extends JpaRepository<MembershipApartment,Long> {
    List<MembershipApartment> findByMembershipIdAndValidUntilIsNull(Long membershipId);

}
