package com.fixflow.backend.membership.dto;

import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.property.ApartmentRelationship;

import java.time.Instant;

public record JoinRequestResponse(
        Long membershipId,
        Long societyId,
        String buildingName,
        String flatNumber,
        ApartmentRelationship relationship,
        MembershipStatus status,
        Instant requestedAt
) {
}