package io.recruitcrm.candidates.auth;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class AuthResponses {
    private AuthResponses() { }
    public record Tokens(String accessToken, String tokenType, Instant accessExpiresAt,
            String refreshToken, Instant refreshExpiresAt, UUID userId, String email, UserRole role,
            Set<String> permissions) { }
    public record Session(UUID id, String deviceInfo, String ipAddress, Instant createdAt,
            Instant expiresAt, Instant lastUsedAt) { }
    public record Registered(UUID id, String email, UserRole role) { }
}
