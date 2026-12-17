package com.fixflow.backend.ticket;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "tickets")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "society_id", nullable = false, updatable = false)
    private Long societyId;

    @Column(name = "apartment_id", updatable = false)
    private Long apartmentId;

    @Column(name = "location")
    private String location;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(name = "created_by_membership_id", nullable = false, updatable = false)
    private Long createdByMembershipId;

    @Column(name = "assigned_to_membership_id")
    private Long assignedToMembershipId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Ticket() {
    }

    public Ticket(
            Long societyId,
            Long apartmentId,
            String location,
            String title,
            String description,
            Long createdByMembershipId) {

        String cleanLocation = (location == null || location.isBlank()) ? null : location.trim();

        // Same rule as chk_tickets_place in V5: a ticket needs a flat or a location
        if (apartmentId == null && cleanLocation == null) {
            throw new IllegalArgumentException("A ticket needs an apartment or a location");
        }

        this.societyId = societyId;
        this.apartmentId = apartmentId;
        this.location = cleanLocation;
        this.title = title;
        this.description = description;
        this.createdByMembershipId = createdByMembershipId;
        this.status = TicketStatus.OPEN;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getSocietyId() { return societyId; }
    public Long getApartmentId() { return apartmentId; }
    public String getLocation() { return location; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TicketStatus getStatus() { return status; }
    public Long getCreatedByMembershipId() { return createdByMembershipId; }
    public Long getAssignedToMembershipId() { return assignedToMembershipId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}