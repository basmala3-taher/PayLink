package com.paylink.notifications;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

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

    private static final NotificationRecorder NO_OP = (id, channel, message, result) -> { };

    private NotificationService serviceWith(FlakySender sender) {
        return new NotificationService(List.of(sender), NO_OP, 3);
    }

    @Test
    void sendsOnFirstAttempt() {
        NotificationResult result =
                serviceWith(new FlakySender(0)).send(1L, NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.SENT, result.status());
        assertEquals(1, result.attempts());
    }

    @Test
    void retriesAndThenSucceeds() {
        NotificationResult result =
                serviceWith(new FlakySender(2)).send(1L, NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.SENT, result.status());
        assertEquals(3, result.attempts());
    }

    @Test
    void marksUndeliveredAfterThreeRetries() {
        FlakySender sender = new FlakySender(Integer.MAX_VALUE);
        NotificationResult result =
                serviceWith(sender).send(1L, NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.UNDELIVERED, result.status());
        assertEquals(4, result.attempts());
        assertEquals(4, sender.calls);
    }

    @Test
    void providerOutageDoesNotBreakPaymentFlow() {
        PaymentEventListener listener =
                new PaymentEventListener(serviceWith(new FlakySender(Integer.MAX_VALUE)));
        PaymentStatusEvent event = new PaymentStatusEvent(1L, 10L, "0100", "COMPLETED", null);
        assertDoesNotThrow(() -> listener.onPaymentStatus(event));
    }

    @Test
    void databaseFailureWhileSavingDoesNotBreakSending() {
        NotificationRecorder failing = (id, channel, message, result) -> {
            throw new IllegalStateException("database down");
        };
        NotificationService service =
                new NotificationService(List.of(new FlakySender(0)), failing, 3);
        NotificationResult result = service.send(1L, NotificationChannel.SMS, "0100", "hello");
        assertEquals(NotificationStatus.SENT, result.status());
    }
}