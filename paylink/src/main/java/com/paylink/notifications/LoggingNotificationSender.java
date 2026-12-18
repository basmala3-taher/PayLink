package com.paylink.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoggingNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationSender.class);

    private final NotificationChannel channel;
    private final boolean down;

    public LoggingNotificationSender(NotificationChannel channel, boolean down) {
        this.channel = channel;
        this.down = down;
    }

    @Override
    public NotificationChannel channel() {
        return channel;
    }

    @Override
    public void send(String recipient, String message) throws Exception {
        if (down) {
            throw new IllegalStateException(channel + " provider is down");
        }
        log.info("[{}] to {}: {}", channel, recipient, message);
    }
}
