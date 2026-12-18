package com.paylink.payment.retry;

import org.junit.jupiter.api.Test;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class RetryPolicyTest {
    private final RetryPolicy policy = new RetryPolicy();

    @Test void usesRequiredRetryIntervals() {
        assertEquals(Duration.ofMinutes(1), policy.getDelayForAttempt(1));
        assertEquals(Duration.ofMinutes(5), policy.getDelayForAttempt(2));
        assertEquals(Duration.ofMinutes(15), policy.getDelayForAttempt(3));
    }

    @Test void stopsAfterThreeAttempts() {
        assertTrue(policy.canRetry(2));
        assertFalse(policy.canRetry(3));
        assertThrows(IllegalArgumentException.class, () -> policy.getDelayForAttempt(4));
    }
}
