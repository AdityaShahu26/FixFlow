package com.fixflow.backend.society.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectSocietyRegistrationRequest(

        @NotBlank(message = "Rejection reason is required")
        @Size(max = 1000, message = "Rejection reason must be at most 1000 characters")
        String reason
) {
}