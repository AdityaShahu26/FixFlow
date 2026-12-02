package com.fixflow.backend.society.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSocietyRegistrationRequest(

        @NotBlank(message = "Society name is required")
        @Size(max = 200, message = "Society name must be at most 200 characters")
        String name,

        @Size(max = 100, message = "Registration number must be at most 100 characters")
        String registrationNumber,

        @NotBlank(message = "Address is required")
        String address,

        @NotBlank(message = "City is required")
        @Size(max = 100, message = "City must be at most 100 characters")
        String city,

        @NotBlank(message = "State is required")
        @Size(max = 100, message = "State must be at most 100 characters")
        String state,

        @NotBlank(message = "Postal code is required")
        @Size(max = 15, message = "Postal code must be at most 15 characters")
        String postalCode
) {
}