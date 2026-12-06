package com.fixflow.backend.building.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBuildingRequest(

        @NotBlank(message = "Building name is required")
        @Size(max = 100, message = "Building name must be at most 100 characters")
        String name
) {
}