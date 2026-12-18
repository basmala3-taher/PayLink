package com.paylink.payment.fraud;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PaymentLimitRuleTest {
    private final PaymentLimitRule rule = new PaymentLimitRule();

    @Test void acceptsMinimumAndBasicDailyBoundary() {
        assertTrue(rule.evaluate(VerificationLevel.BASIC, new BigDecimal("5.00"),
                new BigDecimal("4995.00")).isPassed());
    }

    @Test void rejectsBelowMinimumAndAboveMaximum() {
        assertTrue(rule.evaluate(VerificationLevel.BASIC, new BigDecimal("4.99"),
                BigDecimal.ZERO).isBlocked());
        assertTrue(rule.evaluate(VerificationLevel.VERIFIED, new BigDecimal("10000.01"),
                BigDecimal.ZERO).isBlocked());
    }

    @Test void appliesVerifiedDailyLimit() {
        assertTrue(rule.evaluate(VerificationLevel.VERIFIED, new BigDecimal("10.00"),
                new BigDecimal("29991.00")).isBlocked());
    }
}
