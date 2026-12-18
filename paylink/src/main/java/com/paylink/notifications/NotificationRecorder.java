package com.paylink.notifications;

/** Persists what happened to a notification so "undelivered" survives the request. */
public interface NotificationRecorder {

    void record(long paymentId, NotificationChannel channel, String message, NotificationResult result);
}
