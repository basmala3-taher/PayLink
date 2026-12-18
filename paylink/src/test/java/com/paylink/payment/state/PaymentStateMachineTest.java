package com.paylink.payment.state;

import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class PaymentStateMachineTest {
    private final PaymentStateMachine machine = new PaymentStateMachine();
    private Payment payment() {
        return new Payment(1L, null, 1L, "APP", new BigDecimal("100.00"),
                new BigDecimal("2.50"), new BigDecimal("102.50"), "PAY-1");
    }

    @Test void followsAllowedLifecycle() {
        Payment p = payment();
        machine.transition(p, PaymentStatus.FundsHeld);
        machine.transition(p, PaymentStatus.SentToBiller);
        machine.transition(p, PaymentStatus.Unknown);
        machine.transition(p, PaymentStatus.Completed);
        assertEquals(PaymentStatus.Completed, p.getStatus());
    }

    @Test void rejectsInvalidTransition() {
        Payment p = payment();
        assertThrows(IllegalStateException.class,
                () -> machine.transition(p, PaymentStatus.Completed));
    }

    @Test void finalStatesCannotTransition() {
        Payment p = payment();
        machine.transition(p, PaymentStatus.Rejected);
        assertFalse(machine.canTransition(PaymentStatus.Rejected, PaymentStatus.Refunded));
    }
}
