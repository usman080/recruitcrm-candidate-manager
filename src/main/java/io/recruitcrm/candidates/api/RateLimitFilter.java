package io.recruitcrm.candidates.api;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.recruitcrm.candidates.auth.CurrentActor;
import io.recruitcrm.candidates.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private record Entry(Bucket bucket, AtomicLong touchedAt) { }
    private final Map<String, Entry> buckets = new ConcurrentHashMap<>();
    private final AtomicLong requests = new AtomicLong();
    private final RateLimitProperties properties;
    private final CurrentActor currentActor;

    public RateLimitFilter(RateLimitProperties properties, CurrentActor currentActor) {
        this.properties = properties;
        this.currentActor = currentActor;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!properties.isEnabled()) { chain.doFilter(request, response); return; }
        String path = request.getRequestURI();
        String key;
        int capacity;
        Duration window;
        if (path.startsWith("/api/v1/auth/")) {
            key = "auth:" + request.getRemoteAddr();
            capacity = properties.getAuthCapacity();
            window = properties.getAuthWindow();
        } else if (path.equals("/api/v1/candidates") || path.startsWith("/api/v1/candidates/")) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String identity = authentication instanceof JwtAuthenticationToken ? currentActor.id().toString() : request.getRemoteAddr();
            key = "candidate:" + identity;
            capacity = properties.getCandidateCapacity();
            window = properties.getCandidateWindow();
        } else { chain.doFilter(request, response); return; }

        long now = System.nanoTime();
        Entry entry = buckets.compute(key, (ignored, current) -> {
            if (current == null || now - current.touchedAt().get() > window.multipliedBy(2).toNanos()) {
                return new Entry(Bucket.builder().addLimit(Bandwidth.builder().capacity(capacity)
                        .refillGreedy(capacity, window).build()).build(), new AtomicLong(now));
            }
            current.touchedAt().set(now);
            return current;
        });
        if (requests.incrementAndGet() % 1024 == 0) cleanup(now);
        ConsumptionProbe probe = entry.bucket().tryConsumeAndReturnRemaining(1);
        response.setHeader("X-Rate-Limit-Remaining", Long.toString(probe.getRemainingTokens()));
        if (!probe.isConsumed()) {
            long retrySeconds = Math.max(1, (probe.getNanosToWaitForRefill() + 999_999_999L) / 1_000_000_000L);
            response.setHeader("Retry-After", Long.toString(retrySeconds));
            ProblemResponses.write(response, 429, "Too Many Requests", "Request rate limit exceeded");
            return;
        }
        chain.doFilter(request, response);
    }

    private void cleanup(long now) {
        long expiry = properties.getAuthWindow().compareTo(properties.getCandidateWindow()) >= 0
                ? properties.getAuthWindow().multipliedBy(2).toNanos()
                : properties.getCandidateWindow().multipliedBy(2).toNanos();
        buckets.entrySet().removeIf(entry -> now - entry.getValue().touchedAt().get() > expiry);
        if (buckets.size() > 50_000) {
            int removeCount = buckets.size() - 40_000;
            for (String key : buckets.keySet()) {
                buckets.remove(key);
                if (--removeCount <= 0) break;
            }
        }
    }
}
