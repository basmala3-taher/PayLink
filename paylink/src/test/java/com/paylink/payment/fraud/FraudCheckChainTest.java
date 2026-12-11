package com.paylink.payment.fraud;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FraudCheckChainTest {

    private final FraudCheckChain chain =
            new FraudCheckChain(new VelocityRule(), new PaymentLimitRule());
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 9, 12, 0);

    private FraudContext context(String amount, String dailyTotal, int recent, LocalDateTime blockedUntil) {
        return new FraudContext(10L, VerificationLevel.BASIC, new BigDecimal(amount),
                new BigDecimal(dailyTotal), recent, now, blockedUntil);
    }

    @Test
    void passesWhenEveryRuleIsSatisfied() {
        assertFalse(chain.evaluate(context("100.00", "0.00", 0, null)).isBlocked());
    }

    @Test
    void velocityHandlerStopsTheChainBeforeLimits() {
        // Amount is also above the maximum, but the velocity handler answers first.
        FraudVerdict verdict = chain.evaluate(context("20000.00", "0.00", 5, null));
        assertTrue(verdict.isBlocked());
        assertEquals(FraudVerdict.VELOCITY, verdict.ruleName());
        assertEquals(now.plusMinutes(10), verdict.blockedUntil());
    }

    @Test
    void temporaryBlockIsReportedAsVelocity() {
        FraudVerdict verdict = chain.evaluate(context("100.00", "0.00", 0, now.plusMinutes(3)));
        assertEquals(FraudVerdict.VELOCITY, verdict.ruleName());
    }

    @Test
    void limitHandlerRunsWhenVelocityPasses() {
        FraudVerdict verdict = chain.evaluate(context("100.00", "4950.00", 0, null));
        assertTrue(verdict.isBlocked());
        assertEquals(FraudVerdict.LIMIT, verdict.ruleName());
        assertNull(verdict.blockedUntil());
    }

    @Test
    void newRulesCanBeLinkedWithoutChangingExistingHandlers() {
        FraudCheckHandler alwaysBlock = new FraudCheckHandler() {
            @Override
            protected FraudVerdict check(FraudContext context) {
                return FraudVerdict.blocked("CUSTOM", "custom rule", null);
            }
        };
        FraudCheckHandler head = new VelocityCheckHandler(new VelocityRule());
        head.setNext(alwaysBlock);
        FraudVerdict verdict = new FraudCheckChain(head).evaluate(context("100.00", "0.00", 0, null));
        assertEquals("CUSTOM", verdict.ruleName());
    }
}
