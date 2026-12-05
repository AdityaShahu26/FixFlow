package com.fixflow.backend.society.dto;

import com.fixflow.backend.society.RegistrationRequestStatus;
import com.fixflow.backend.society.SocietyRegistrationRequest;

import java.time.Instant;

public record MySocietyRegistrationRequestResponse(
        Long id,
        String name,
        String registrationNumber,
        String address,
        String city,
        String state,
        String postalCode,
        RegistrationRequestStatus status,
        Instant createdAt,
        Instant reviewedAt,
        String rejectionReason,
        Long societyId
) {

    public static MySocietyRegistrationRequestResponse from(SocietyRegistrationRequest request) {
        return new MySocietyRegistrationRequestResponse(
                request.getId(),
                request.getName(),
                request.getRegistrationNumber(),
                request.getAddress(),
                request.getCity(),
                request.getState(),
                request.getPostalCode(),
                request.getStatus(),
                request.getCreatedAt(),
                request.getReviewedAt(),
                request.getRejectionReason(),
                request.getSociety() != null ? request.getSociety().getId() : null
        );
    }
}