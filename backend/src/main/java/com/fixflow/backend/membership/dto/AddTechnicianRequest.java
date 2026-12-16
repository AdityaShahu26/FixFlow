package com.fixflow.backend.membership.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AddTechnicianRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        String email
) {
}