package com.paylink.notifications;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationConfig {

    @Bean
    NotificationSender smsSender(@Value("${paylink.notifications.sms-down:false}") boolean down) {
        return new LoggingNotificationSender(NotificationChannel.SMS, down);
    }

    @Bean
    NotificationSender emailSender() {
        return new LoggingNotificationSender(NotificationChannel.EMAIL, false);
    }

    @Bean
    NotificationSender pushSender() {
        return new LoggingNotificationSender(NotificationChannel.PUSH, false);
    }
}
