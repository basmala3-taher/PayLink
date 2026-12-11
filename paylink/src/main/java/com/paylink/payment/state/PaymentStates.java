package com.paylink.payment.state;

import com.paylink.payment.domain.PaymentStatus;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Registry of the concrete payment states (Initiated ... Refunded). */
public final class PaymentStates {

    private static final Map<PaymentStatus, PaymentState> STATES = new EnumMap<>(PaymentStatus.class);

    static {
        register(new InitiatedState());
        register(new FundsHeldState());
        register(new SentToBillerState());
        register(new UnknownState());
        register(new FailedState());
        register(new FinalState(PaymentStatus.Completed));
        register(new FinalState(PaymentStatus.Rejected));
        register(new FinalState(PaymentStatus.Refunded));
    }

    private PaymentStates() {
    }

    private static void register(PaymentState state) {
        STATES.put(state.status(), state);
    }

    public static PaymentState of(PaymentStatus status) {
        PaymentState state = STATES.get(Objects.requireNonNull(status, "Status is required"));
        if (state == null) {
            throw new IllegalStateException("No state registered for " + status);
        }
        return state;
    }

    private static final class InitiatedState implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.Initiated; }
        public Set<PaymentStatus> allowedNext() {
            return Set.of(PaymentStatus.FundsHeld, PaymentStatus.Rejected);
        }
    }

    private static final class FundsHeldState implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.FundsHeld; }
        public Set<PaymentStatus> allowedNext() { return Set.of(PaymentStatus.SentToBiller); }
    }

    private static final class SentToBillerState implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.SentToBiller; }
        public Set<PaymentStatus> allowedNext() {
            return Set.of(PaymentStatus.Completed, PaymentStatus.Failed, PaymentStatus.Unknown);
        }
    }

    private static final class UnknownState implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.Unknown; }
        public Set<PaymentStatus> allowedNext() {
            return Set.of(PaymentStatus.Completed, PaymentStatus.Failed);
        }
    }

    private static final class FailedState implements PaymentState {
        public PaymentStatus status() { return PaymentStatus.Failed; }
        public Set<PaymentStatus> allowedNext() { return Set.of(PaymentStatus.Refunded); }
    }

    /** Completed, Rejected and Refunded: no further transitions. */
    private static final class FinalState implements PaymentState {
        private final PaymentStatus status;

        FinalState(PaymentStatus status) { this.status = status; }

        public PaymentStatus status() { return status; }
        public Set<PaymentStatus> allowedNext() { return Set.of(); }
    }
}
