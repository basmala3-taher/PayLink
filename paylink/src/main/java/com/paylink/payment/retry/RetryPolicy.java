package com.paylink.payment.retry;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public class RetryPolicy {
    private final List<Duration> retryDelays;

    public RetryPolicy() {
        this(List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15)));
    }

    public RetryPolicy(List<Duration> retryDelays) {
        this.retryDelays = List.copyOf(Objects.requireNonNull(retryDelays));
        if (this.retryDelays.size() != 3 || this.retryDelays.stream().anyMatch(d -> d == null || d.isNegative() || d.isZero())) {
            throw new IllegalArgumentException("Exactly three positive retry delays are required");
        }
    }

    public int getMaxAttempts() { return retryDelays.size(); }

    public Duration getDelayForAttempt(int attemptNumber) {
        if (attemptNumber < 1 || attemptNumber > retryDelays.size()) {
            throw new IllegalArgumentException("Invalid retry attempt number");
        }
        return retryDelays.get(attemptNumber - 1);
    }

    public boolean canRetry(int attempts) { return attempts < getMaxAttempts(); }
}
