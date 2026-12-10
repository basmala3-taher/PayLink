package com.paylink.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "paylink.notifications.sms-down=true")
class NotificationPersistenceTest {

    @Autowired
    NotificationService service;

    @Autowired
    NotificationRepository notifications;

    @Autowired
    NotificationAttemptRepository attempts;

    @Test
    void smsOutageIsSavedAsUndeliveredWithFourAttempts() {
        service.send(9001L, NotificationChannel.SMS, "0100", "hello");

        List<NotificationEntity> saved = notifications.findByPaymentIdOrderByIdAsc(9001);
        assertEquals(1, saved.size());
        assertEquals("SMS", saved.get(0).getChannel());
        assertEquals("Undelivered", saved.get(0).getStatus());
        assertEquals(4,
                attempts.findByNotificationIdOrderByAttemptNumberAsc(saved.get(0).getId()).size());
    }

    @Test
    void pushStillWorksWhileSmsIsDown() {
        service.send(9002L, NotificationChannel.PUSH, "10", "hello");

        List<NotificationEntity> saved = notifications.findByPaymentIdOrderByIdAsc(9002);
        assertEquals(1, saved.size());
        assertEquals("Sent", saved.get(0).getStatus());
        assertEquals(1,
                attempts.findByNotificationIdOrderByAttemptNumberAsc(saved.get(0).getId()).size());
    }
}