package com.paylink.payment.fraud;

import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class VelocityRuleTest {
    private final VelocityRule rule = new VelocityRule();

    @Test void sixthPaymentBlocksForTenMinutes() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 9, 10, 0);
        VelocityCheckResult result = rule.evaluate(5, now, null);
        assertTrue(result.isBlocked());
        assertEquals(now.plusMinutes(10), result.blockedUntil());
    }

    @Test void existingBlockRemainsActive() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 9, 10, 0);
        assertTrue(rule.evaluate(0, now, now.plusMinutes(2)).isBlocked());
    }
}
