package io.recruitcrm.candidates.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("security.rate-limit")
@Validated
public class RateLimitProperties {
    private boolean enabled = true;
    @Min(1) private int authCapacity = 10;
    @NotNull
    private Duration authWindow = Duration.ofMinutes(1);
    @Min(1) private int candidateCapacity = 60;
    @NotNull
    private Duration candidateWindow = Duration.ofMinutes(1);
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getAuthCapacity() { return authCapacity; }
    public void setAuthCapacity(int authCapacity) { this.authCapacity = authCapacity; }
    public Duration getAuthWindow() { return authWindow; }
    public void setAuthWindow(Duration authWindow) { this.authWindow = authWindow; }
    public int getCandidateCapacity() { return candidateCapacity; }
    public void setCandidateCapacity(int candidateCapacity) { this.candidateCapacity = candidateCapacity; }
    public Duration getCandidateWindow() { return candidateWindow; }
    public void setCandidateWindow(Duration candidateWindow) { this.candidateWindow = candidateWindow; }
}
