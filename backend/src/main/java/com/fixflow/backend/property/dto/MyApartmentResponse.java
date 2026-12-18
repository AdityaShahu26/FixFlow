package com.fixflow.backend.property.dto;

import com.fixflow.backend.property.ApartmentRelationship;
import com.fixflow.backend.property.MembershipApartment;

public record MyApartmentResponse(
        Long apartmentId,
        String buildingName,
        String flatNumber,
        ApartmentRelationship relationship
) {

    public static MyApartmentResponse from(MembershipApartment link) {
        return new MyApartmentResponse(
                link.getApartment().getId(),
                link.getApartment().getBuilding().getName(),
                link.getApartment().getFlatNumber(),
                link.getRelationship()
        );
    }
}