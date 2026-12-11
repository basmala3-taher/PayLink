package com.paylink.payment.retry;

import com.paylink.payment.application.PaymentService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class PaymentRetryScheduler {
    private final RetrySchedulePort retrySchedulePort;
    private final PaymentService paymentService;

    public PaymentRetryScheduler(RetrySchedulePort retrySchedulePort,
                                  PaymentService paymentService) {
        this.retrySchedulePort = retrySchedulePort;
        this.paymentService = paymentService;
    }

    @Scheduled(fixedDelayString = "${paylink.payment.retry.poll-interval-ms:30000}")
    public void runDueRetries() {
        for (RetrySchedule due : retrySchedulePort.findDueRetries(LocalDateTime.now())) {
            try {
                paymentService.processRetry(due);
            } catch (RuntimeException ignored) {
                // A transient worker failure must not stop processing other due retries.
            }
        }
    }
}
