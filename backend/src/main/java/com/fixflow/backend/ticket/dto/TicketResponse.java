package com.fixflow.backend.ticket.dto;

import com.fixflow.backend.ticket.Ticket;
import com.fixflow.backend.ticket.TicketStatus;

import java.time.Instant;

public record TicketResponse(
        Long id,
        Long societyId,
        Long apartmentId,
        String location,
        String title,
        String description,
        TicketStatus status,
        Instant createdAt
) {

    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getSocietyId(),
                ticket.getApartmentId(),
                ticket.getLocation(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getCreatedAt()
        );
    }
}