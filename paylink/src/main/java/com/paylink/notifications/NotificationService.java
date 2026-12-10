package com.paylink.notifications;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final Map<NotificationChannel, NotificationSender> senders =
            new EnumMap<>(NotificationChannel.class);
    private final NotificationRecorder recorder;
    private final int maxRetries;

    public NotificationService(
            List<NotificationSender> senderList,
            NotificationRecorder recorder,
            @Value("${paylink.notifications.max-retries:3}") int maxRetries) {
        senderList.forEach(s -> senders.put(s.channel(), s));
        this.recorder = recorder;
        this.maxRetries = maxRetries;
    }

    public NotificationResult send(long paymentId, NotificationChannel channel,
            String recipient, String message) {
        NotificationResult result = deliver(channel, recipient, message);
        try {
            recorder.record(paymentId, channel, message, result);
        } catch (Exception e) {
            log.error("Could not save notification for payment {}", paymentId, e);
        }
        return result;
    }

    private NotificationResult deliver(NotificationChannel channel, String recipient,
            String message) {
        NotificationSender sender = senders.get(channel);
        if (sender == null) {
            log.warn("No sender configured for channel {}", channel);
            return new NotificationResult(channel, NotificationStatus.UNDELIVERED, 0);
        }

        int maxAttempts = 1 + maxRetries;
        int attempts = 0;
        while (attempts < maxAttempts) {
            attempts++;
            try {
                sender.send(recipient, message);
                return new NotificationResult(channel, NotificationStatus.SENT, attempts);
            } catch (Exception e) {
                log.warn("{} attempt {}/{} failed: {}", channel, attempts, maxAttempts,
                        e.getMessage());
            }
        }
        log.error("{} notification marked UNDELIVERED after {} attempts", channel, attempts);
        return new NotificationResult(channel, NotificationStatus.UNDELIVERED, attempts);
    }
}