package com.fixflow.backend.society.dto;

import com.fixflow.backend.society.RegistrationRequestStatus;
import com.fixflow.backend.society.SocietyRegistrationRequest;

import java.time.Instant;

public record SocietyRegistrationRequestResponse(
        Long id,
        String name,
        String registrationNumber,
        String address,
        String city,
        String state,
        String postalCode,
        RegistrationRequestStatus status,
        Instant createdAt
) {

    public static SocietyRegistrationRequestResponse from(SocietyRegistrationRequest request) {
        return new SocietyRegistrationRequestResponse(
                request.getId(),
                request.getName(),
                request.getRegistrationNumber(),
                request.getAddress(),
                request.getCity(),
                request.getState(),
                request.getPostalCode(),
                request.getStatus(),
                request.getCreatedAt()
        );
    }
}