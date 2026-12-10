package com.paylink.notifications;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentEventListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);

    private final NotificationService notificationService;

    public PaymentEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPaymentStatus(PaymentStatusEvent event) {
        try {
            String message = buildMessage(event);
            if (message == null) {
                return;
            }
            notificationService.send(event.paymentId(), NotificationChannel.SMS,
                    event.customerPhone(), message);
            notificationService.send(event.paymentId(), NotificationChannel.PUSH,
                    String.valueOf(event.customerId()), message);
        } catch (Exception e) {
            log.error("Notification handling failed for payment {}", event.paymentId(), e);
        }
    }

    private String buildMessage(PaymentStatusEvent event) {
        if ("COMPLETED".equals(event.status())) {
            return "Your payment " + event.paymentId() + " was completed.";
        }
        if ("FAILED".equals(event.status())) {
            return "Your payment " + event.paymentId() + " failed: " + event.reason();
        }
        return null;
    }
}