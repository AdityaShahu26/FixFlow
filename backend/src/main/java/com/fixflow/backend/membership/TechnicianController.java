package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.AddTechnicianRequest;
import com.fixflow.backend.membership.dto.MemberResponse;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/technicians")
public class TechnicianController {

    private final TechnicianService technicianService;

    public TechnicianController(TechnicianService technicianService) {
        this.technicianService = technicianService;
    }

    @PostMapping
    public ResponseEntity<MemberResponse> add(
            @PathVariable Long societyId,
            @Valid @RequestBody AddTechnicianRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        MemberResponse response =
                technicianService.add(userDetails.getUserId(), societyId, request.email());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}