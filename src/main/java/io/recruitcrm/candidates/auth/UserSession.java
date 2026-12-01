package io.recruitcrm.candidates.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_sessions")
public class UserSession {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;
    @Column(name = "token_family_id", nullable = false)
    private UUID tokenFamilyId;
    @Column(name = "device_info", length = 512)
    private String deviceInfo;
    @Column(name = "ip_address", length = 64)
    private String ipAddress;
    @Column(nullable = false)
    private boolean revoked;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "last_used_at")
    private Instant lastUsedAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Version @Column(nullable = false)
    private long version;

    protected UserSession() { }
    public UserSession(UUID userId, String tokenHash, UUID familyId, String deviceInfo, String ipAddress, Instant expiresAt) {
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.tokenFamilyId = familyId;
        this.deviceInfo = deviceInfo;
        this.ipAddress = ipAddress;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }
    public void revoke() { this.revoked = true; }
    public void markUsed() { this.lastUsedAt = Instant.now(); }
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getTokenHash() { return tokenHash; }
    public UUID getTokenFamilyId() { return tokenFamilyId; }
    public String getDeviceInfo() { return deviceInfo; }
    public String getIpAddress() { return ipAddress; }
    public boolean isRevoked() { return revoked; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getLastUsedAt() { return lastUsedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
