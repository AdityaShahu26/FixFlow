package com.fixflow.backend.society;

import com.fixflow.backend.society.dto.AdminSocietyRegistrationRequestResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.fixflow.backend.user.CustomUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import com.fixflow.backend.society.dto.RejectSocietyRegistrationRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/society-registration-requests")
public class AdminSocietyRegistrationRequestController {

    private final AdminSocietyRegistrationRequestService adminService;

    public AdminSocietyRegistrationRequestController(
            AdminSocietyRegistrationRequestService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public ResponseEntity<List<AdminSocietyRegistrationRequestResponse>> list(
            @RequestParam(defaultValue = "PENDING") RegistrationRequestStatus status) {

        return ResponseEntity.ok(adminService.listByStatus(status));
    }

    @PostMapping("/{requestId}/approve")
    public ResponseEntity<AdminSocietyRegistrationRequestResponse> approve(
            @PathVariable Long requestId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(adminService.approve(requestId, userDetails.getUserId()));
    }

    @PostMapping("/{requestId}/reject")
    public ResponseEntity<AdminSocietyRegistrationRequestResponse> reject(
            @PathVariable Long requestId,
            @Valid @RequestBody RejectSocietyRegistrationRequest body,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                adminService.reject(requestId, userDetails.getUserId(), body.reason()));
    }
}