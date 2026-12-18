
package com.paylink.payment.retry;

import java.time.LocalDateTime;
import java.util.Objects;

public record RetrySchedule(
        String paymentReference,
        int attemptNumber,
        LocalDateTime nextRetryAt
) {
    public RetrySchedule {
        Objects.requireNonNull(paymentReference);
        Objects.requireNonNull(nextRetryAt);

        if (attemptNumber < 1 || attemptNumber > 3) {
            throw new IllegalArgumentException("Retry attempts must be between 1 and 3");
        }
    }
}
