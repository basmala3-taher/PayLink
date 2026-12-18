
package com.paylink.payment.application.port.out;

import com.paylink.payment.domain.Payment;

public interface PaymentEventPublisher {

    void publishPaymentCreated(Payment payment);

    void publishPaymentStatusChanged(
            Payment payment,
            String previousStatus
    );

    default void publishPaymentStatusChanged(Payment payment, String previousStatus, String reason) {
        publishPaymentStatusChanged(payment, previousStatus);
    }
}
