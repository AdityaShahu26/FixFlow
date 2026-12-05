package com.fixflow.backend.society;

import com.fixflow.backend.society.dto.CreateSocietyRegistrationRequest;
import com.fixflow.backend.society.dto.MySocietyRegistrationRequestResponse;
import com.fixflow.backend.society.dto.SocietyRegistrationRequestResponse;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/society-registration-requests")
public class SocietyRegistrationRequestController {

    private final SocietyRegistrationRequestService requestService;

    public SocietyRegistrationRequestController(
            SocietyRegistrationRequestService requestService) {
        this.requestService = requestService;
    }

    @PostMapping
    public ResponseEntity<SocietyRegistrationRequestResponse> submit(
            @Valid @RequestBody CreateSocietyRegistrationRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        SocietyRegistrationRequestResponse response =
                requestService.submit(userDetails.getUserId(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/mine")
    public ResponseEntity<List<MySocietyRegistrationRequestResponse>> mine(Authentication authentication){

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(requestService.findMine(userDetails.getUserId()));
    }
}