package com.fixflow.backend.property.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateApartmentRequest(

        @NotBlank(message = "Flat number is required")
        @Size(max = 30, message = "Flat number must be at most 30 characters")
        String flatNumber,


        @Min(value = 0, message = "Floor number must be between 0 and 50")
        @Max(value = 50, message = "Floor number must be between 0 and 50")
        Integer floorNumber
) {
}