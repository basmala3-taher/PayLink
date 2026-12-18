package com.paylink.notifications;

public record NotificationResult(
        NotificationChannel channel,
        NotificationStatus status,
        int attempts) {
}
