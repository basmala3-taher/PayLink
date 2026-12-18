package com.paylink.payment.fraud;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/** Immutable input shared by every handler in the fraud-check chain. */
public record FraudContext(
        Long customerId,
        VerificationLevel verificationLevel,
        BigDecimal amount,
        BigDecimal dailyTotal,
        int recentPayments,
        LocalDateTime now,
        LocalDateTime blockedUntil
) {
    public FraudContext {
        Objects.requireNonNull(customerId, "Customer ID is required");
        Objects.requireNonNull(verificationLevel, "Verification level is required");
        Objects.requireNonNull(amount, "Amount is required");
        Objects.requireNonNull(dailyTotal, "Daily total is required");
        Objects.requireNonNull(now, "Current time is required");
    }
}
