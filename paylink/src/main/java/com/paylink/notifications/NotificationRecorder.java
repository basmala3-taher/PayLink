package com.paylink.notifications;

public interface NotificationRecorder {

    void record(long paymentId, NotificationChannel channel, String message,
            NotificationResult result);
}