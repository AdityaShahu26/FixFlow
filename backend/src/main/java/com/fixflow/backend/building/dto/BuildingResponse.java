package com.fixflow.backend.building.dto;

import com.fixflow.backend.building.Building;

import java.time.Instant;

public record BuildingResponse(
        Long id,
        String name,
        Instant createdAt
) {

    public static BuildingResponse from(Building building) {
        return new BuildingResponse(
                building.getId(),
                building.getName(),
                building.getCreatedAt()
        );
    }
}