package com.paylink.payment.state;

import com.paylink.payment.domain.PaymentStatus;

import java.util.Set;

/**
 * State pattern: every payment status is an object that knows which statuses
 * may follow it. The transition table of the Student Brief (section 2.5)
 * lives in these classes, not in a switch statement in the service.
 */
public interface PaymentState {

    PaymentStatus status();

    Set<PaymentStatus> allowedNext();

    default boolean canMoveTo(PaymentStatus target) {
        return allowedNext().contains(target);
    }

    default boolean isFinal() {
        return allowedNext().isEmpty();
    }
}
