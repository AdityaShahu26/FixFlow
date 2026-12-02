package com.fixflow.backend.platform;

import com.fixflow.backend.user.User;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "platform_admins")
public class PlatformAdmin {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public PlatformAdmin() {
    }

    public PlatformAdmin(User user) {
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public Long getUserId() {
        return userId;
    }

    public User getUser() {
        return user;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}