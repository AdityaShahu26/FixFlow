package com.fixflow.backend.property;

import com.fixflow.backend.property.dto.ApartmentResponse;
import com.fixflow.backend.property.dto.CreateApartmentRequest;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/buildings/{buildingId}/apartments")
public class ApartmentController {

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @PostMapping
    public ResponseEntity<ApartmentResponse> create(
            @PathVariable Long societyId,
            @PathVariable Long buildingId,
            @Valid @RequestBody CreateApartmentRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        ApartmentResponse response =
                apartmentService.create(userDetails.getUserId(), societyId, buildingId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ApartmentResponse>> list(
            @PathVariable Long societyId,
            @PathVariable Long buildingId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                apartmentService.list(userDetails.getUserId(), societyId, buildingId));
    }
}