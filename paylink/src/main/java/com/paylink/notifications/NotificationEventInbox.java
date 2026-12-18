package com.paylink.notifications;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventInbox {

    private final JdbcTemplate jdbc;

    public NotificationEventInbox(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean tryRegister(long paymentId, String status) {
        int inserted = jdbc.update(
            """
            IF NOT EXISTS (
                SELECT 1
                FROM dbo.NotificationEventInbox WITH (UPDLOCK, HOLDLOCK)
                WHERE PaymentID = ? AND Status = ?
            )
            BEGIN
                INSERT INTO dbo.NotificationEventInbox (PaymentID, Status)
                VALUES (?, ?)
            END
            """,
            paymentId, status, paymentId, status
        );

        return inserted > 0;
    }
}
