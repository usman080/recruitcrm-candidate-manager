package io.recruitcrm.candidates.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SessionMaintenance {
    private final UserSessionRepository sessions;
    public SessionMaintenance(UserSessionRepository sessions) { this.sessions = sessions; }

    @Scheduled(cron = "${security.sessions.cleanup-cron:0 15 3 * * *}", zone = "UTC")
    @Transactional
    public void removeExpiredSessions() {
        sessions.deleteExpiredBefore(Instant.now().minus(30, ChronoUnit.DAYS));
    }
}
