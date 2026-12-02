package com.fixflow.backend.society;

import com.fixflow.backend.platform.PlatformAdmin;
import com.fixflow.backend.user.User;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "society_registration_requests")
public class SocietyRegistrationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false, updatable = false)
    private User requestedBy;

    @Column(nullable = false)
    private String name;

    @Column(name = "registration_number")
    private String registrationNumber;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    @Column(name = "postal_code", nullable = false)
    private String postalCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RegistrationRequestStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private PlatformAdmin reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "society_id")
    private Society society;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public SocietyRegistrationRequest() {
    }

    public SocietyRegistrationRequest(
            User requestedBy,
            String name,
            String registrationNumber,
            String address,
            String city,
            String state,
            String postalCode) {

        this.requestedBy = requestedBy;
        this.name = name;
        this.registrationNumber = registrationNumber;
        this.address = address;
        this.city = city;
        this.state = state;
        this.postalCode = postalCode;
        this.status = RegistrationRequestStatus.PENDING;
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

    public void approve(PlatformAdmin admin, Society createdSociety) {
        requirePending();
        this.status = RegistrationRequestStatus.APPROVED;
        this.reviewedBy = admin;
        this.reviewedAt = Instant.now();
        this.society = createdSociety;
    }

    public void reject(PlatformAdmin admin, String reason) {
        requirePending();
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        this.status = RegistrationRequestStatus.REJECTED;
        this.reviewedBy = admin;
        this.reviewedAt = Instant.now();
        this.rejectionReason = reason;
    }

    private void requirePending() {
        if (status != RegistrationRequestStatus.PENDING) {
            throw new IllegalStateException("Request has already been reviewed");
        }
    }

    public Long getId() { return id; }
    public User getRequestedBy() { return requestedBy; }
    public String getName() { return name; }
    public String getRegistrationNumber() { return registrationNumber; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPostalCode() { return postalCode; }
    public RegistrationRequestStatus getStatus() { return status; }
    public PlatformAdmin getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getRejectionReason() { return rejectionReason; }
    public Society getSociety() { return society; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}