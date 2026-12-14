package com.fixflow.backend.membership.dto;

import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;

import java.time.Instant;

public record JoinRequestDecisionResponse(
        Long membershipId,
        MembershipStatus status,
        Instant joinedAt,
        String rejectionReason
) {

    public static JoinRequestDecisionResponse from(SocietyMembership membership) {
        return new JoinRequestDecisionResponse(
                membership.getId(),
                membership.getStatus(),
                membership.getJoinedAt(),
                membership.getRejectionReason()
        );
    }
}