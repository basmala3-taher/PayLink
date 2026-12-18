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

    private NotificationService serviceWith(NotificationSender sender) {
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
    void failedPaymentNotificationIncludesTheBillerReason() {
        class CapturingSender implements NotificationSender {
            String message;
            @Override public NotificationChannel channel() { return NotificationChannel.SMS; }
            @Override public void send(String recipient, String value) { message = value; }
        }
        CapturingSender sender = new CapturingSender();
        PaymentEventListener listener = new PaymentEventListener(serviceWith(sender));
        listener.onPaymentStatus(new PaymentStatusEvent(22L, 10L, "0100", "FAILED",
                "AQUACO_LIMIT: Amount exceeds AquaCo limit"));
        org.junit.jupiter.api.Assertions.assertTrue(sender.message.contains("AQUACO_LIMIT"));
        org.junit.jupiter.api.Assertions.assertTrue(sender.message.contains("Amount exceeds AquaCo limit"));
    }

    @Test
    void providerOutageDoesNotBreakPaymentFlow() {
        FlakySender sender = new FlakySender(Integer.MAX_VALUE);
        PaymentEventListener listener = new PaymentEventListener(serviceWith(sender));
        PaymentStatusEvent event =
                new PaymentStatusEvent(1L, 10L, "0100", "COMPLETED", null);
        assertDoesNotThrow(() -> listener.onPaymentStatus(event));
    }

    @Test
    void undeliveredResultIsRecordedForThePayment() {
        NotificationRecorder recorder = org.mockito.Mockito.mock(NotificationRecorder.class);
        NotificationService service = new NotificationService(
                List.of(new FlakySender(Integer.MAX_VALUE)), 3, recorder);

        NotificationResult result = service.send(NotificationChannel.SMS, "0100", "hello", 42L);

        assertEquals(NotificationStatus.UNDELIVERED, result.status());
        assertEquals(4, result.attempts());
        org.mockito.Mockito.verify(recorder).record(42L, NotificationChannel.SMS, "hello", result);
    }

    @Test
    void recorderFailureNeverBreaksNotificationDelivery() {
        NotificationRecorder recorder = org.mockito.Mockito.mock(NotificationRecorder.class);
        org.mockito.Mockito.doThrow(new IllegalStateException("db down"))
                .when(recorder).record(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
        NotificationService service = new NotificationService(List.of(new FlakySender(0)), 3, recorder);

        NotificationResult result = service.send(NotificationChannel.SMS, "0100", "hello", 7L);

        assertEquals(NotificationStatus.SENT, result.status());
    }
}
