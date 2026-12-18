
package com.paylink.payment.state;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;

import java.util.Objects;

public class PaymentStateMachine {

    public boolean canTransition(
            PaymentStatus currentStatus,
            PaymentStatus newStatus
    ) {
        Objects.requireNonNull(currentStatus, "Current status is required");
        Objects.requireNonNull(newStatus, "New status is required");

        return PaymentStates.of(currentStatus).canMoveTo(newStatus);
    }

    public void transition(Payment payment, PaymentStatus newStatus) {

        Objects.requireNonNull(payment, "Payment is required");
        Objects.requireNonNull(newStatus, "New status is required");

        PaymentStatus currentStatus = payment.getStatus();

        if (!canTransition(currentStatus, newStatus)) {
            throw new IllegalStateException(
                    "Invalid payment transition from "
                            + currentStatus + " to " + newStatus
            );
        }

        payment.updateStatus(newStatus);
    }
}

