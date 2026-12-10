package com.paylink.notifications;

import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaNotificationRecorder implements NotificationRecorder {

    private static final int MAX_MESSAGE_LENGTH = 500;

    private final NotificationRepository notifications;
    private final NotificationAttemptRepository attempts;

    public JpaNotificationRecorder(NotificationRepository notifications,
            NotificationAttemptRepository attempts) {
        this.notifications = notifications;
        this.attempts = attempts;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(long paymentId, NotificationChannel channel, String message,
            NotificationResult result) {
        String text = message.length() > MAX_MESSAGE_LENGTH
                ? message.substring(0, MAX_MESSAGE_LENGTH)
                : message;
        NotificationEntity saved = notifications.save(new NotificationEntity(
                Math.toIntExact(paymentId), text, channelName(channel), statusName(result.status())));

        LocalDateTime now = LocalDateTime.now();
        for (int i = 1; i <= result.attempts(); i++) {
            boolean lastAndSent = i == result.attempts() && result.status() == NotificationStatus.SENT;
            attempts.save(new NotificationAttemptEntity(
                    saved.getId(), i, lastAndSent ? "Sent" : "Failed", now));
        }
    }

    private static String channelName(NotificationChannel channel) {
        return switch (channel) {
            case SMS -> "SMS";
            case EMAIL -> "Email";
            case PUSH -> "Push";
        };
    }

    private static String statusName(NotificationStatus status) {
        return status == NotificationStatus.SENT ? "Sent" : "Undelivered";
    }
}