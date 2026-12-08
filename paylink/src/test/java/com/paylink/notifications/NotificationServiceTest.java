package com.paylink.notifications;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    /** Fails the first N calls, then succeeds. */
    static class FlakySender implements NotificationSender {
        private final int failFirst;
        int calls = 0;

        FlakySender(int failFirst) {
            this.failFirst = failFirst;
        }

        @Override
        public NotificationChannel channel() {
            return NotificationChannel.SMS;
        }

        @Override
        public void send(String recipient, String message) throws Exception {
            calls++;
            if (calls <= failFirst) {
                throw new IllegalStateException("provider down");
            }
        }
    }

    private NotificationService serviceWith(FlakySender sender) {
        return new NotificationService(List.of(sender), 3);
    }

    @Test
    void sendsOnFirstAttempt() {
        FlakySender sender = new FlakySender(0);
        NotificationResult result =
                serviceWith(sender).send(NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.SENT, result.status());
        assertEquals(1, result.attempts());
    }

    @Test
    void retriesAndThenSucceeds() {
        FlakySender sender = new FlakySender(2);
        NotificationResult result =
                serviceWith(sender).send(NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.SENT, result.status());
        assertEquals(3, result.attempts());
    }

    @Test
    void marksUndeliveredAfterThreeRetries() {
        FlakySender sender = new FlakySender(Integer.MAX_VALUE);
        NotificationResult result =
                serviceWith(sender).send(NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.UNDELIVERED, result.status());
        assertEquals(4, result.attempts());
        assertEquals(4, sender.calls);
    }

    @Test
    void providerOutageDoesNotBreakPaymentFlow() {
        FlakySender sender = new FlakySender(Integer.MAX_VALUE);
        PaymentEventListener listener = new PaymentEventListener(serviceWith(sender));
        PaymentStatusEvent event =
                new PaymentStatusEvent(1L, 10L, "0100", "COMPLETED", null);
        assertDoesNotThrow(() -> listener.onPaymentStatus(event));
    }
}