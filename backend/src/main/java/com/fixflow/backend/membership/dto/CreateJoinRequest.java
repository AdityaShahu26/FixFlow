package com.fixflow.backend.membership.dto;

import com.fixflow.backend.property.ApartmentRelationship;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateJoinRequest(

        @NotBlank(message = "Building name is required")
        @Size(max = 100, message = "Building name must be at most 100 characters")
        String buildingName,

        @NotBlank(message = "Flat number is required")
        @Size(max = 30, message = "Flat number must be at most 30 characters")
        String flatNumber,

        @NotNull(message = "Relationship is required")
        ApartmentRelationship relationship
) {
}