package com.paylink.notifications;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Writes one Notification row and one NotificationAttempt row per delivery attempt. */
@Component
public class JdbcNotificationRecorder implements NotificationRecorder {

    private final JdbcTemplate jdbc;

    public JdbcNotificationRecorder(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void record(long paymentId, NotificationChannel channel, String message, NotificationResult result) {
        boolean sent = result.status() == NotificationStatus.SENT;
        String text = message == null ? "" : (message.length() > 500 ? message.substring(0, 500) : message);
        Long notificationId = jdbc.queryForObject(
                "INSERT INTO Notification(PaymentID,Message,Channel,Status) VALUES(?,?,?,?); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",
                Long.class, paymentId, text, channelLabel(channel), sent ? "Sent" : "Undelivered");
        for (int attempt = 1; attempt <= result.attempts(); attempt++) {
            boolean last = attempt == result.attempts();
            jdbc.update("INSERT INTO NotificationAttempt(NotificationID,AttemptNumber,Status,AttemptedAt) VALUES(?,?,?,SYSUTCDATETIME())",
                    notificationId, attempt, last && sent ? "Sent" : "Failed");
        }
    }

    static String channelLabel(NotificationChannel channel) {
        return switch (channel) {
            case SMS -> "SMS";
            case PUSH -> "Push";
            case EMAIL -> "Email";
        };
    }
}
