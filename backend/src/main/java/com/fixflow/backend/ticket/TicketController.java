package com.fixflow.backend.ticket;

import com.fixflow.backend.ticket.dto.CreateTicketRequest;
import com.fixflow.backend.ticket.dto.TicketResponse;
import com.fixflow.backend.user.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/societies/{societyId}/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> list(
            @PathVariable Long societyId,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        return ResponseEntity.ok(ticketService.list(userDetails.getUserId(), societyId));
    }


    @PostMapping
    public ResponseEntity<TicketResponse> create(
            @PathVariable Long societyId,
            @Valid @RequestBody CreateTicketRequest request,
            Authentication authentication) {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        TicketResponse response = ticketService.create(userDetails.getUserId(), societyId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}