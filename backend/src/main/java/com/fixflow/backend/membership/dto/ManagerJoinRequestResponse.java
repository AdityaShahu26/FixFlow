package com.fixflow.backend.membership.dto;

import com.fixflow.backend.membership.MembershipStatus;
import com.fixflow.backend.membership.SocietyMembership;
import com.fixflow.backend.property.Apartment;
import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.property.MembershipApartment;
import com.fixflow.backend.user.User;

import java.time.Instant;

public record ManagerJoinRequestResponse(
        Long membershipId,
        Applicant applicant,
        String buildingName,
        String flatNumber,
        ApartmentRelationship relationship,
        MembershipStatus status,
        Instant requestedAt,
        String rejectionReason
) {

    public record Applicant(String fullName, String email, String phoneNumber) {
        static Applicant from(User user) {
            return new Applicant(user.getFullName(), user.getEmail(), user.getPhoneNumber());
        }
    }

    public static ManagerJoinRequestResponse from(MembershipApartment link) {
        SocietyMembership membership = link.getMembership();
        Apartment apartment = link.getApartment();

        return new ManagerJoinRequestResponse(
                membership.getId(),
                Applicant.from(membership.getUser()),
                apartment.getBuilding().getName(),
                apartment.getFlatNumber(),
                link.getRelationship(),
                membership.getStatus(),
                membership.getUpdatedAt(),
                membership.getRejectionReason()
        );
    }
}