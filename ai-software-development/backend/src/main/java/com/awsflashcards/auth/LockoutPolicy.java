package com.awsflashcards.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Component
public class LockoutPolicy {

    private final int maxAttempts;
    private final Duration window;
    private final Duration lockoutDuration;
    private final Clock clock;

    public LockoutPolicy(
            @Value("${app.lockout.max-attempts:5}") int maxAttempts,
            @Value("${app.lockout.window-minutes:15}") int windowMinutes,
            @Value("${app.lockout.duration-minutes:15}") int durationMinutes,
            Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofMinutes(windowMinutes);
        this.lockoutDuration = Duration.ofMinutes(durationMinutes);
        this.clock = clock;
    }

    public boolean isLocked(User user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now(clock));
    }

    public void recordFailure(User user) {
        Instant now = Instant.now(clock);
        Instant lastFailed = user.getLastFailedAt();

        if (lastFailed == null || lastFailed.isBefore(now.minus(window))) {
            user.setFailedAttemptCount(1);
        } else {
            user.setFailedAttemptCount(user.getFailedAttemptCount() + 1);
        }

        user.setLastFailedAt(now);

        if (user.getFailedAttemptCount() >= maxAttempts) {
            user.setLockedUntil(now.plus(lockoutDuration));
        }
    }

    public void recordSuccess(User user) {
        user.setFailedAttemptCount(0);
        user.setLastFailedAt(null);
        user.setLockedUntil(null);
    }
}
