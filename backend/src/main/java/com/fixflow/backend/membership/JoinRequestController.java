package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.CreateJoinRequest;
import com.fixflow.backend.membership.dto.JoinRequestResponse;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/join-requests")
public class JoinRequestController {

    private final JoinRequestService joinRequestService;

    public JoinRequestController(JoinRequestService joinRequestService) {
        this.joinRequestService = joinRequestService;
    }

    @PostMapping
    public ResponseEntity<JoinRequestResponse> create(
            @PathVariable Long societyId,
            @Valid @RequestBody CreateJoinRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        JoinRequestResponse response =
                joinRequestService.create(userDetails.getUserId(), societyId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}