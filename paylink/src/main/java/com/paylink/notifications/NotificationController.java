package com.paylink.notifications;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    public record AttemptView(int attemptNumber, String status, LocalDateTime attemptedAt) {
    }

    public record NotificationView(String channel, String status, String message,
            List<AttemptView> attempts) {
    }

    private final NotificationRepository notifications;
    private final NotificationAttemptRepository attempts;

    public NotificationController(NotificationRepository notifications,
            NotificationAttemptRepository attempts) {
        this.notifications = notifications;
        this.attempts = attempts;
    }

    @GetMapping("/payment/{paymentId}")
    public List<NotificationView> byPayment(@PathVariable("paymentId") int paymentId) {
        return notifications.findByPaymentIdOrderByIdAsc(paymentId).stream()
                .map(n -> new NotificationView(
                        n.getChannel(),
                        n.getStatus(),
                        n.getMessage(),
                        attempts.findByNotificationIdOrderByAttemptNumberAsc(n.getId()).stream()
                                .map(a -> new AttemptView(
                                        a.getAttemptNumber(), a.getStatus(), a.getAttemptedAt()))
                                .toList()))
                .toList();
    }
}