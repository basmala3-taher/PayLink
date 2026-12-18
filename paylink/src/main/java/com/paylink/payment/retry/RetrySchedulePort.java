
package com.paylink.payment.retry;

import java.time.LocalDateTime;
import java.util.List;

public interface RetrySchedulePort {

    void schedule(RetrySchedule schedule);

    List<RetrySchedule> findDueRetries(LocalDateTime currentTime);

    void remove(String paymentReference);

    void removeAttempt(String paymentReference, int attemptNumber);
}
