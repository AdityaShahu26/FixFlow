package com.fixflow.backend.property;

import com.fixflow.backend.property.dto.MyApartmentResponse;
import com.fixflow.backend.user.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/my-apartments")
public class MyApartmentController {

    private final MyApartmentService myApartmentService;

    public MyApartmentController(MyApartmentService myApartmentService) {
        this.myApartmentService = myApartmentService;
    }

    @GetMapping
    public ResponseEntity<List<MyApartmentResponse>> list(
            @PathVariable Long societyId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(myApartmentService.list(userDetails.getUserId(), societyId));
    }
}