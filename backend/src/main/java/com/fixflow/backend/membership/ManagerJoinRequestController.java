package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.ManagerJoinRequestResponse;
import com.fixflow.backend.user.CustomUserDetails;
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
}