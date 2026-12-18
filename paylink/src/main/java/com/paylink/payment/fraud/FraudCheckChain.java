package com.paylink.payment.fraud;

import java.util.Objects;

/** Builds the standard chain: velocity / blocked account first, then payment limits. */
public class FraudCheckChain {

    private final FraudCheckHandler head;

    public FraudCheckChain(VelocityRule velocityRule, PaymentLimitRule paymentLimitRule) {
        FraudCheckHandler velocity = new VelocityCheckHandler(Objects.requireNonNull(velocityRule));
        velocity.setNext(new PaymentLimitCheckHandler(Objects.requireNonNull(paymentLimitRule)));
        this.head = velocity;
    }

    public FraudCheckChain(FraudCheckHandler head) {
        this.head = Objects.requireNonNull(head);
    }

    public FraudVerdict evaluate(FraudContext context) {
        return head.handle(Objects.requireNonNull(context));
    }
}
