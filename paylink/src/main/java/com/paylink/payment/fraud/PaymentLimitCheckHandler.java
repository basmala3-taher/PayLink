package com.paylink.payment.fraud;

import java.util.Objects;

/** Enforces the single-payment minimum/maximum and the daily limit. */
public class PaymentLimitCheckHandler extends FraudCheckHandler {

    private final PaymentLimitRule rule;

    public PaymentLimitCheckHandler(PaymentLimitRule rule) {
        this.rule = Objects.requireNonNull(rule);
    }

    @Override
    protected FraudVerdict check(FraudContext context) {
        FraudCheckResult result = rule.evaluate(
                context.verificationLevel(), context.amount(), context.dailyTotal());
        if (result.isBlocked()) {
            return FraudVerdict.blocked(FraudVerdict.LIMIT, result.reason(), null);
        }
        return FraudVerdict.passed();
    }
}
