package com.awsflashcards.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static java.time.temporal.ChronoUnit.SECONDS;

class LockoutPolicyTest {

    private Clock clock;
    private LockoutPolicy policy;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        policy = new LockoutPolicy(5, 15, 15, clock);
    }

    @Test
    void recordFailure_withinWindow_increments() {
        User user = userWithFailedAt(1, Instant.now(clock).minus(Duration.ofMinutes(5)));
        policy.recordFailure(user);
        assertThat(user.getFailedAttemptCount()).isEqualTo(2);
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void recordFailure_afterWindowExpires_resetsCounter() {
        User user = userWithFailedAt(4, Instant.now(clock).minus(Duration.ofMinutes(20)));
        policy.recordFailure(user);
        assertThat(user.getFailedAttemptCount()).isEqualTo(1);
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void recordFailure_atFifthInWindow_setsLock() {
        User user = userWithFailedAt(4, Instant.now(clock).minus(Duration.ofMinutes(5)));
        policy.recordFailure(user);
        assertThat(user.getFailedAttemptCount()).isEqualTo(5);
        assertThat(user.getLockedUntil()).isNotNull();
        assertThat(user.getLockedUntil())
                .isCloseTo(Instant.now(clock).plus(Duration.ofMinutes(15)), within(2, SECONDS));
    }

    @Test
    void isLocked_beforeUntil_true() {
        User user = new User("a@b.com", "userA", "hash");
        user.setLockedUntil(Instant.now(clock).plus(Duration.ofMinutes(10)));
        assertThat(policy.isLocked(user)).isTrue();
    }

    @Test
    void isLocked_afterUntil_false() {
        User user = new User("a@b.com", "userA", "hash");
        user.setLockedUntil(Instant.now(clock).minus(Duration.ofMinutes(1)));
        assertThat(policy.isLocked(user)).isFalse();
    }

    @Test
    void isLocked_nullLockedUntil_false() {
        User user = new User("a@b.com", "userA", "hash");
        assertThat(policy.isLocked(user)).isFalse();
    }

    @Test
    void recordSuccess_clearsCounters() {
        User user = userWithFailedAt(3, Instant.now(clock).minus(Duration.ofMinutes(2)));
        user.setLockedUntil(Instant.now(clock).plus(Duration.ofMinutes(10)));
        policy.recordSuccess(user);
        assertThat(user.getFailedAttemptCount()).isZero();
        assertThat(user.getLastFailedAt()).isNull();
        assertThat(user.getLockedUntil()).isNull();
    }

    private User userWithFailedAt(int count, Instant lastFailed) {
        User user = new User("a@b.com", "userA", "hash");
        user.setFailedAttemptCount(count);
        user.setLastFailedAt(lastFailed);
        return user;
    }
}
