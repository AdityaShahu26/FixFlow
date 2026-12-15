package com.fixflow.backend.membership;

import com.fixflow.backend.membership.dto.MemberResponse;
import com.fixflow.backend.user.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/members")
public class SocietyMemberController {

    private final SocietyMemberService societyMemberService;

    public SocietyMemberController(SocietyMemberService societyMemberService) {
        this.societyMemberService = societyMemberService;
    }

    @GetMapping
    public ResponseEntity<List<MemberResponse>> list(
            @PathVariable Long societyId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(
                societyMemberService.list(userDetails.getUserId(), societyId));
    }
}