package com.fixflow.backend.membership.dto;

import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;

import java.time.Instant;

public record MemberResponse(
        Long membershipId,
        String fullName,
        String email,
        String phoneNumber,
        MembershipRole role,
        MembershipStatus status,
        Instant joinedAt
) {

    public static MemberResponse from(SocietyMembership membership) {
        return new MemberResponse(
                membership.getId(),
                membership.getUser().getFullName(),
                membership.getUser().getEmail(),
                membership.getUser().getPhoneNumber(),
                membership.getRole(),
                membership.getStatus(),
                membership.getJoinedAt()
        );
    }
}