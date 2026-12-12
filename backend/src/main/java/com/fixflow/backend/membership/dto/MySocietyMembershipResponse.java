package com.fixflow.backend.membership.dto;

import com.fixflow.backend.membership.MembershipRole;
import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;

import java.time.Instant;

public record MySocietyMembershipResponse(
        Long societyId,
        String societyName,
        MembershipRole role,
        MembershipStatus status,
        Instant joinedAt,
        String rejectionReason
) {

    public static MySocietyMembershipResponse from(SocietyMembership membership) {
        return new MySocietyMembershipResponse(
                membership.getSociety().getId(),
                membership.getSociety().getName(),
                membership.getRole(),
                membership.getStatus(),
                membership.getJoinedAt(),
                membership.getRejectionReason()
        );
    }
}