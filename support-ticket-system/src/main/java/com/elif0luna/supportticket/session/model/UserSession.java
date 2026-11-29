package com.elif0luna.supportticket.session.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import com.elif0luna.supportticket.model.User;
import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Index;

@Entity 
@Table (name = "user_sessions", 
indexes={
    @Index(name= "idx_user_sessions_user_id", columnList = "user_id")
})
public class UserSession {
    @Id 
    @GeneratedValue (strategy= GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional=false)
    @JoinColumn (name = "user_id", nullable = false)
    private User user;

    @Column(length=512)
    private String deviceInfo;

    @Column(length=45)
    private String ipAddress;

    public UUID getId() {
        return id;
    }
    public void setId(UUID id) {
        this.id = id;
    }
    public User getUser() {
        return user;
    }
    public void setUser(User user) {
        this.user = user;
    }
    public String getDeviceInfo() {
        return deviceInfo;
    }
    public void setDeviceInfo(String deviceInfo) {
        this.deviceInfo = deviceInfo;
    }
    public String getIpAddress() {
        return ipAddress;
    }
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
    public Instant getCreatedAt() {
        return createdAt;
    }
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
    public Instant getExpiresAt() {
        return expiresAt;
    }
    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }
    public Instant getLastUsedAt() {
        return lastUsedAt;
    }
    public void setLastUsedAt(Instant lastUsedAt) {
        this.lastUsedAt = lastUsedAt;
    }
    public Instant getRevokedAt() {
        return revokedAt;
    }
    public void setRevokedAt(Instant revokedAt) {
        this.revokedAt = revokedAt;
    }
    public String getUserAgent() {
        return userAgent;
    }
    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }
    @Column(nullable=false)
    private Instant createdAt;

    @Column(nullable=false)
    private Instant expiresAt;
    private Instant lastUsedAt;
    private Instant revokedAt;

    @Column(length = 128)
    private String userAgent;
}
