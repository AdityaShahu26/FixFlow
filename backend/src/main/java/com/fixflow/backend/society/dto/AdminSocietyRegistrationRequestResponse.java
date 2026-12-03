package com.fixflow.backend.society.dto;

import com.fixflow.backend.society.RegistrationRequestStatus;
import com.fixflow.backend.society.SocietyRegistrationRequest;
import com.fixflow.backend.user.User;

import java.time.Instant;

public record AdminSocietyRegistrationRequestResponse(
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
        Requester requester
) {

    public record Requester(
            Long id,
            String fullName,
            String email,
            String phoneNumber
    ) {
        static Requester from(User user) {
            return new Requester(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhoneNumber()
            );
        }
    }

    public static AdminSocietyRegistrationRequestResponse from(SocietyRegistrationRequest request) {
        return new AdminSocietyRegistrationRequestResponse(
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
                Requester.from(request.getRequestedBy())
        );
    }
}