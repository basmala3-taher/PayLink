package com.paylink.notifications;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "paylink.events.broker-enabled", havingValue = "true")
public class PaymentBrokerNotificationListener {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentBrokerNotificationListener.class);

    private final ObjectMapper mapper;
    private final NotificationService notifications;
    private final NotificationEventInbox eventInbox;

    public PaymentBrokerNotificationListener(
            ObjectMapper mapper,
            NotificationService notifications,
            NotificationEventInbox eventInbox) {
        this.mapper = mapper;
        this.notifications = notifications;
        this.eventInbox = eventInbox;
    }

    @RabbitListener(queues = RabbitEventConfiguration.NOTIFICATIONS_QUEUE)
    public void onMessage(String json) throws Exception {
        PaymentStatusEvent event = mapper.readValue(json, PaymentStatusEvent.class);

        String message = "COMPLETED".equals(event.status())
                ? "Your payment " + event.paymentId() + " was completed."
                : ("FAILED".equals(event.status()) || "REJECTED".equals(event.status()))
                ? "Your payment " + event.paymentId() + " was not completed: " + event.reason()
                : null;

        if (message == null) {
            return;
        }

        if (!eventInbox.tryRegister(event.paymentId(), event.status())) {
            log.info("Duplicate notification event ignored for payment {}", event.paymentId());
            return;
        }

        notifications.send(
                NotificationChannel.SMS,
                event.customerPhone(),
                message,
                event.paymentId());

        notifications.send(
                NotificationChannel.PUSH,
                String.valueOf(event.customerId()),
                message,
                event.paymentId());

        if (event.customerEmail() != null && !event.customerEmail().isBlank()) {
            notifications.send(
                    NotificationChannel.EMAIL,
                    event.customerEmail(),
                    message,
                    event.paymentId());
        }

        log.info("Processed notification event for payment {}", event.paymentId());
    }
}
