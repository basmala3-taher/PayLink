package com.paylink.notifications;

public interface NotificationSender {

    NotificationChannel channel();

    void send(String recipient, String message) throws Exception;
}
