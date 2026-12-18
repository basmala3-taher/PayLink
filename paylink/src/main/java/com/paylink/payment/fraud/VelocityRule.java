package com.paylink.payment.fraud;

import java.time.LocalDateTime;
import java.util.Objects;

public class VelocityRule {

    private final int maxPayments;
    private final int windowSeconds;
    private final int blockMinutes;

    public VelocityRule() { this(5, 60, 10); }

    public VelocityRule(int maxPayments, int windowSeconds, int blockMinutes) {
        if (maxPayments < 1 || windowSeconds < 1 || blockMinutes < 1) {
            throw new IllegalArgumentException("Velocity settings must be positive");
        }
        this.maxPayments = maxPayments;
        this.windowSeconds = windowSeconds;
        this.blockMinutes = blockMinutes;
    }

    public int getWindowSeconds() { return windowSeconds; }

    public VelocityCheckResult evaluate(
            int paymentsInLast60Seconds,
            LocalDateTime now,
            LocalDateTime blockedUntil
    ) {
        Objects.requireNonNull(now, "now cannot be null");

        if (paymentsInLast60Seconds < 0) {
            throw new IllegalArgumentException(
                    "Payment count cannot be negative"
            );
        }

        if (blockedUntil != null && now.isBefore(blockedUntil)) {
            return new VelocityCheckResult(
                    FraudDecision.BLOCKED,
                    "Account is temporarily blocked",
                    blockedUntil
            );
        }

        if (paymentsInLast60Seconds >= maxPayments) {
            return new VelocityCheckResult(
                    FraudDecision.BLOCKED,
                    "Velocity payment threshold exceeded",
                    now.plusMinutes(blockMinutes)
            );
        }

        return new VelocityCheckResult(
                FraudDecision.PASSED,
                "Velocity check passed",
                null
        );
    }
}
