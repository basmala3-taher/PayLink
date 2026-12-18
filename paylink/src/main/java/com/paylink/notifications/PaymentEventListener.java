package com.paylink.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Component
@ConditionalOnProperty(name="paylink.events.broker-enabled", havingValue="false", matchIfMissing=true)
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    private final NotificationService notificationService;

    public PaymentEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @EventListener
    public void onPaymentStatus(PaymentStatusEvent event) {
        try {
            String message = buildMessage(event);
            if (message == null) {
                return;
            }
            notificationService.send(NotificationChannel.SMS, event.customerPhone(), message, event.paymentId());
            notificationService.send(NotificationChannel.PUSH, String.valueOf(event.customerId()), message, event.paymentId());
            if (event.customerEmail() != null && !event.customerEmail().isBlank()) {
                notificationService.send(NotificationChannel.EMAIL, event.customerEmail(), message, event.paymentId());
            }
        } catch (Exception e) {
            log.error("Notification handling failed for payment {}", event.paymentId(), e);
        }
    }

    private String buildMessage(PaymentStatusEvent event) {
        if ("COMPLETED".equals(event.status())) {
            return "Your payment " + event.paymentId() + " was completed.";
        }
        if ("FAILED".equals(event.status()) || "REJECTED".equals(event.status())) {
            return "Your payment " + event.paymentId() + " was not completed: " + event.reason();
        }
        return null;
    }
}
