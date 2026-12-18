package com.paylink.payment.fraud;

import java.util.Objects;

/**
 * Chain of Responsibility: each handler checks one rule and either stops the
 * chain with a BLOCKED verdict or passes the request to the next handler.
 * New rules (for example a blocked-account rule) are added by writing a new
 * handler and linking it; PaymentService does not change.
 */
public abstract class FraudCheckHandler {

    private FraudCheckHandler next;

    /** Links the next handler and returns it so calls can be chained. */
    public FraudCheckHandler setNext(FraudCheckHandler next) {
        this.next = Objects.requireNonNull(next, "Next handler is required");
        return next;
    }

    public final FraudVerdict handle(FraudContext context) {
        FraudVerdict verdict = check(context);
        if (verdict.isBlocked() || next == null) {
            return verdict;
        }
        return next.handle(context);
    }

    /** Applies this handler's single rule. */
    protected abstract FraudVerdict check(FraudContext context);
}
