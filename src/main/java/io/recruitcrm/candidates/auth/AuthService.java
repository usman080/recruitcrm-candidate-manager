package io.recruitcrm.candidates.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    private static final Duration REFRESH_TTL = Duration.ofDays(7);
    private final UserRepository users;
    private final UserSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final SecureRandom secureRandom = new SecureRandom();
    private final String dummyPasswordHash;

    public AuthService(UserRepository users, UserSessionRepository sessions,
            PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder) {
        this.users = users;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public AuthResponses.Registered register(AuthRequests.Register request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidAuthRequestException("Password must be at most 72 UTF-8 bytes");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) throw new DuplicateAccountException();
        try {
            AppUser user = users.saveAndFlush(new AppUser(email, passwordEncoder.encode(request.password()), UserRole.HIRING_MANAGER));
            return new AuthResponses.Registered(user.getId(), user.getEmail(), user.getRole());
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateAccountException();
        }
    }

    @Transactional
    public AuthResponses.Tokens login(AuthRequests.Login request, String deviceInfo, String ipAddress) {
        AppUser user = users.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        boolean passwordMatches = passwordEncoder.matches(request.password(),
                user == null ? dummyPasswordHash : user.getPasswordHash());
        if (user == null || !user.isEnabled() || !passwordMatches) {
            throw new AuthException("Email or password is incorrect");
        }
        user = users.findByIdForUpdate(user.getId()).filter(AppUser::isEnabled)
                .orElseThrow(() -> new AuthException("Account is unavailable"));
        UUID familyId = UUID.randomUUID();
        String refresh = randomToken();
        Instant refreshExpiry = Instant.now().plus(REFRESH_TTL);
        sessions.save(new UserSession(user.getId(), hash(refresh), familyId, cleanDeviceInfo(deviceInfo), ipAddress, refreshExpiry));
        return tokens(user, refresh, refreshExpiry);
    }

    @Transactional(noRollbackFor = RefreshTokenReuseException.class)
    public AuthResponses.Tokens refresh(AuthRequests.Refresh request, String deviceInfo, String ipAddress) {
        String tokenHash = hash(request.refreshToken());
        UserSession observed = sessions.findByTokenHash(tokenHash)
                .orElseThrow(() -> new AuthException("Refresh token is invalid or expired"));
        AppUser user = users.findByIdForUpdate(observed.getUserId()).filter(AppUser::isEnabled)
                .orElseThrow(() -> new AuthException("Account is unavailable"));
        UserSession session = sessions.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new AuthException("Refresh token is invalid or expired"));
        if (session.isRevoked()) {
            sessions.revokeFamily(session.getTokenFamilyId());
            throw new RefreshTokenReuseException();
        }
        if (session.getExpiresAt().isBefore(Instant.now())) {
            throw new AuthException("Refresh token is invalid or expired");
        }
        session.revoke();
        session.markUsed();
        String nextRefresh = randomToken();
        Instant refreshExpiry = Instant.now().plus(REFRESH_TTL);
        sessions.save(new UserSession(user.getId(), hash(nextRefresh), session.getTokenFamilyId(),
                cleanDeviceInfo(deviceInfo), ipAddress, refreshExpiry));
        return tokens(user, nextRefresh, refreshExpiry);
    }

    @Transactional
    public void logout(AuthRequests.Logout request, UUID actorId) {
        String tokenHash = hash(request.refreshToken());
        sessions.findByTokenHash(tokenHash).filter(session -> session.getUserId().equals(actorId))
                .ifPresent(ignored -> users.findByIdForUpdate(actorId));
        sessions.findByTokenHashForUpdate(tokenHash).filter(session -> session.getUserId().equals(actorId))
                .ifPresent(UserSession::revoke);
    }

    @Transactional
    public void logoutAll(UUID actorId) {
        users.findByIdForUpdate(actorId).orElseThrow(() -> new AuthException("Account is unavailable"));
        sessions.revokeAllForUser(actorId);
    }

    @Transactional(readOnly = true)
    public List<AuthResponses.Session> sessions(UUID actorId) {
        return sessions.findActiveByUserId(actorId).stream().map(session -> new AuthResponses.Session(
                session.getId(), session.getDeviceInfo(), session.getIpAddress(), session.getCreatedAt(),
                session.getExpiresAt(), session.getLastUsedAt())).toList();
    }

    @Transactional
    public void revokeSession(UUID actorId, UUID sessionId) {
        users.findByIdForUpdate(actorId).orElseThrow(() -> new AuthException("Account is unavailable"));
        sessions.revokeSession(sessionId, actorId);
    }

    private AuthResponses.Tokens tokens(AppUser user, String refresh, Instant refreshExpiry) {
        Instant now = Instant.now();
        Instant accessExpiry = now.plus(ACCESS_TTL);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("candidate-manager").issuedAt(now)
                .expiresAt(accessExpiry).subject(user.getEmail()).claim("uid", user.getId().toString())
                .claim("role", user.getRole().name()).claim("permissions", user.getRole().permissions()).build();
        String access = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponses.Tokens(access, "Bearer", accessExpiry, refresh, refreshExpiry,
                user.getId(), user.getEmail(), user.getRole(), user.getRole().permissions());
    }

    private String randomToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String cleanDeviceInfo(String deviceInfo) {
        if (deviceInfo == null || deviceInfo.isBlank()) return null;
        return deviceInfo.length() <= 512 ? deviceInfo : deviceInfo.substring(0, 512);
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
