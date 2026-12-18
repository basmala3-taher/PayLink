package com.paylink.notifications;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

class PaymentEventListenerTest {

    @Test
    void rejectedPaymentSendsFailureNotifications() {
        NotificationService notifications = mock(NotificationService.class);
        PaymentEventListener listener = new PaymentEventListener(notifications);
        PaymentStatusEvent event = new PaymentStatusEvent(
                42L, 7L, "+201000000000", null, "REJECTED", "Daily payment limit exceeded");

        listener.onPaymentStatus(event);

        verify(notifications).send(NotificationChannel.SMS, "+201000000000",
                "Your payment 42 was not completed: Daily payment limit exceeded", 42L);
        verify(notifications).send(NotificationChannel.PUSH, "7",
                "Your payment 42 was not completed: Daily payment limit exceeded", 42L);
    }
}
