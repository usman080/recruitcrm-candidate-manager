package io.recruitcrm.candidates.auth;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    Optional<UserSession> findByTokenHash(String hash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSession s where s.tokenHash = :hash")
    Optional<UserSession> findByTokenHashForUpdate(@Param("hash") String hash);
    @Query("select s from UserSession s where s.userId = :userId and s.revoked = false and s.expiresAt > CURRENT_TIMESTAMP order by s.createdAt desc")
    List<UserSession> findActiveByUserId(@Param("userId") UUID userId);
    @Modifying
    @Query("update UserSession s set s.revoked = true where s.tokenFamilyId = :familyId and s.revoked = false")
    int revokeFamily(@Param("familyId") UUID familyId);
    @Modifying
    @Query("update UserSession s set s.revoked = true where s.userId = :userId and s.revoked = false")
    int revokeAllForUser(@Param("userId") UUID userId);
    @Modifying
    @Query("update UserSession s set s.revoked = true where s.id = :sessionId and s.userId = :userId and s.revoked = false")
    int revokeSession(@Param("sessionId") UUID sessionId, @Param("userId") UUID userId);

    @Modifying
    @Query("delete from UserSession s where s.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") java.time.Instant cutoff);
}
