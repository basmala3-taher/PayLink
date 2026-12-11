
package com.paylink.payment.fraud;

import java.math.BigDecimal;
import java.util.Objects;

public class PaymentLimitRule {

    private final BigDecimal minPayment;
    private final BigDecimal maxPayment;
    private final BigDecimal basicDailyLimit;
    private final BigDecimal verifiedDailyLimit;

    public PaymentLimitRule() {
        this(new BigDecimal("5.00"), new BigDecimal("10000.00"),
                new BigDecimal("5000.00"), new BigDecimal("30000.00"));
    }

    public PaymentLimitRule(BigDecimal minPayment, BigDecimal maxPayment,
                            BigDecimal basicDailyLimit, BigDecimal verifiedDailyLimit) {
        this.minPayment = Objects.requireNonNull(minPayment);
        this.maxPayment = Objects.requireNonNull(maxPayment);
        this.basicDailyLimit = Objects.requireNonNull(basicDailyLimit);
        this.verifiedDailyLimit = Objects.requireNonNull(verifiedDailyLimit);
        if (minPayment.signum() <= 0 || maxPayment.compareTo(minPayment) < 0
                || basicDailyLimit.signum() <= 0 || verifiedDailyLimit.signum() <= 0) {
            throw new IllegalArgumentException("Invalid payment limit configuration");
        }
    }

    public FraudCheckResult evaluate(
            VerificationLevel level,
            BigDecimal amount,
            BigDecimal dailyTotal
    ) {
        Objects.requireNonNull(level);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(dailyTotal);

        if (amount.compareTo(minPayment) < 0) {
            return new FraudCheckResult(
                    FraudDecision.BLOCKED,
                    "Payment amount is below the minimum limit"
            );
        }

        if (amount.compareTo(maxPayment) > 0) {
            return new FraudCheckResult(
                    FraudDecision.BLOCKED,
                    "Payment amount exceeds the maximum limit"
            );
        }

        BigDecimal dailyLimit =
                level == VerificationLevel.BASIC
                        ? basicDailyLimit
                        : verifiedDailyLimit;

        if (dailyTotal.add(amount).compareTo(dailyLimit) > 0) {
            return new FraudCheckResult(
                    FraudDecision.BLOCKED,
                    "Daily payment limit exceeded"
            );
        }

        return new FraudCheckResult(
                FraudDecision.PASSED,
                "Payment passed limit checks"
        );
    }
}
