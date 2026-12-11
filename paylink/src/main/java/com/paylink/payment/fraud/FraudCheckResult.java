
package com.paylink.payment.fraud;

public record FraudCheckResult(
        FraudDecision decision,
        String reason
) {
    public boolean isPassed() {
        return decision == FraudDecision.PASSED;
    }

    public boolean isBlocked() {
        return decision == FraudDecision.BLOCKED;
    }
}
