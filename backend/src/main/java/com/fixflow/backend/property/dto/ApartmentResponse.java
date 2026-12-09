package com.fixflow.backend.property.dto;

import com.fixflow.backend.property.Apartment;

import java.time.Instant;

public record ApartmentResponse(
        Long id,
        Long buildingId,
        String flatNumber,
        Integer floorNumber,
        Instant createdAt
) {

    public static ApartmentResponse from(Apartment apartment) {
        return new ApartmentResponse(
                apartment.getId(),
                apartment.getBuilding().getId(),
                apartment.getFlatNumber(),
                apartment.getFloorNumber(),
                apartment.getCreatedAt()
        );
    }
}