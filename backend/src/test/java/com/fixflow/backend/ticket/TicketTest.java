package com.fixflow.backend.ticket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TicketTest {

    @Test
    void shouldStartAsOpenWithNoTechnician() {

        Ticket ticket = new Ticket(3L, 1L, null, "Tap leaking", "Kitchen tap leaks", 4L);

        assertEquals(TicketStatus.OPEN, ticket.getStatus());
        assertNull(ticket.getAssignedToMembershipId());
        assertNull(ticket.getLocation());
    }

    @Test
    void shouldAcceptCommonAreaTicketWithLocationOnlyAndTrimIt() {

        Ticket ticket = new Ticket(3L, null, "  Tower A lift  ", "Lift stuck", "Stuck on floor 2", 3L);

        assertNull(ticket.getApartmentId());
        assertEquals("Tower A lift", ticket.getLocation());
    }

    @Test
    void shouldRejectTicketWithNeitherApartmentNorLocation() {

        assertThrows(IllegalArgumentException.class,
                () -> new Ticket(3L, null, null, "Title", "Description", 3L));
        assertThrows(IllegalArgumentException.class,
                () -> new Ticket(3L, null, "   ", "Title", "Description", 3L));
    }
}