package com.paylink.payment.fraud;

import java.util.Objects;

/** Blocks accounts that are temporarily blocked or exceed the velocity threshold. */
public class VelocityCheckHandler extends FraudCheckHandler {

    private final VelocityRule rule;

    public VelocityCheckHandler(VelocityRule rule) {
        this.rule = Objects.requireNonNull(rule);
    }

    @Override
    protected FraudVerdict check(FraudContext context) {
        VelocityCheckResult result = rule.evaluate(
                context.recentPayments(), context.now(), context.blockedUntil());
        if (result.isBlocked()) {
            return FraudVerdict.blocked(FraudVerdict.VELOCITY, result.reason(), result.blockedUntil());
        }
        return FraudVerdict.passed();
    }
}
