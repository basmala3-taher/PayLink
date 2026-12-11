package com.paylink.payment.fraud;

import java.time.LocalDateTime;

/** Result of the whole fraud chain: which rule (if any) stopped the payment. */
public record FraudVerdict(
        FraudDecision decision,
        String reason,
        String ruleName,
        LocalDateTime blockedUntil
) {
    public static final String VELOCITY = "VELOCITY";
    public static final String LIMIT = "LIMIT";

    public static FraudVerdict passed() {
        return new FraudVerdict(FraudDecision.PASSED, "All fraud checks passed", null, null);
    }

    public static FraudVerdict blocked(String ruleName, String reason, LocalDateTime blockedUntil) {
        return new FraudVerdict(FraudDecision.BLOCKED, reason, ruleName, blockedUntil);
    }

    public boolean isBlocked() {
        return decision == FraudDecision.BLOCKED;
    }
}
