package com.fixflow.backend.building;

import com.fixflow.backend.building.dto.BuildingResponse;
import com.fixflow.backend.building.dto.CreateBuildingRequest;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/buildings")
public class BuildingController {

    private final BuildingService buildingService;

    public BuildingController(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    @PostMapping
    public ResponseEntity<BuildingResponse> create(
            @PathVariable Long societyId,
            @Valid @RequestBody CreateBuildingRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        BuildingResponse response =
                buildingService.create(userDetails.getUserId(), societyId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<BuildingResponse>> list(
            @PathVariable Long societyId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(buildingService.list(userDetails.getUserId(), societyId));
    }
}