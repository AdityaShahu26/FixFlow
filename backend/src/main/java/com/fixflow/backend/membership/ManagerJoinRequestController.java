package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.JoinRequestDecisionResponse;
import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.membership.dto.RejectJoinRequest;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/join-requests")
public class ManagerJoinRequestController {

    private final ManagerJoinRequestService managerJoinRequestService;

    public ManagerJoinRequestController(ManagerJoinRequestService managerJoinRequestService) {
        this.managerJoinRequestService = managerJoinRequestService;
    }

    @GetMapping
    public ResponseEntity<List<ManagerJoinRequestResponse>> list(
            @PathVariable Long societyId,
            @RequestParam(defaultValue = "PENDING") MembershipStatus status,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                managerJoinRequestService.list(userDetails.getUserId(), societyId, status));
    }
    @PostMapping("/{membershipId}/approve")
    public ResponseEntity<JoinRequestDecisionResponse> approve(
            @PathVariable Long societyId,
            @PathVariable Long membershipId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                managerJoinRequestService.approve(userDetails.getUserId(), societyId, membershipId));
    }

    @PostMapping("/{membershipId}/reject")
    public ResponseEntity<JoinRequestDecisionResponse> reject(
            @PathVariable Long societyId,
            @PathVariable Long membershipId,
            @Valid @RequestBody RejectJoinRequest body,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(managerJoinRequestService.reject(
                userDetails.getUserId(), societyId, membershipId, body.reason()));
    }
}