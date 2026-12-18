
package com.paylink.payment.fraud;

import java.time.LocalDateTime;

public record VelocityCheckResult(
        FraudDecision decision,
        String reason,
        LocalDateTime blockedUntil
) {
    public boolean isBlocked() {
        return decision == FraudDecision.BLOCKED;
    }
}
