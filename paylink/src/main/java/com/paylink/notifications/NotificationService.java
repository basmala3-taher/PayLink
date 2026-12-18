package com.paylink.notifications;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final Map<NotificationChannel, NotificationSender> senders =
            new EnumMap<>(NotificationChannel.class);
    private final int maxRetries;
    private final NotificationRecorder recorder;

    @Autowired
    public NotificationService(
            List<NotificationSender> senderList,
            @Value("${paylink.notifications.max-retries:3}") int maxRetries,
            NotificationRecorder recorder) {
        senderList.forEach(s -> senders.put(s.channel(), s));
        this.maxRetries = maxRetries;
        this.recorder = recorder;
    }

    /** Test-friendly constructor: results are returned but not persisted. */
    public NotificationService(List<NotificationSender> senderList, int maxRetries) {
        this(senderList, maxRetries, null);
    }

    /**
     * Sends the message and records every attempt for the payment, so a notification that
     * stays undelivered after the retries is visible in the database.
     */
    public NotificationResult send(NotificationChannel channel, String recipient, String message, Long paymentId) {
        NotificationResult result = send(channel, recipient, message);
        if (recorder != null && paymentId != null && paymentId > 0) {
            try {
                recorder.record(paymentId, channel, message, result);
            } catch (RuntimeException e) {
                log.warn("Could not record {} notification for payment {}: {}", channel, paymentId, e.getMessage());
            }
        }
        return result;
    }

    public NotificationResult send(NotificationChannel channel, String recipient, String message) {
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
                log.warn("{} attempt {}/{} failed: {}", channel, attempts, maxAttempts, e.getMessage());
            }
        }
        log.error("{} notification marked UNDELIVERED after {} attempts", channel, attempts);
        return new NotificationResult(channel, NotificationStatus.UNDELIVERED, attempts);
    }
}
