package com.paylink.payment.state;

import com.paylink.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static com.paylink.payment.domain.PaymentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/** Verifies the State objects against the transition table of the Student Brief (2.5). */
class PaymentStatesTest {

    @Test
    void everyStatusHasExactlyTheTransitionsOfTheBrief() {
        assertEquals(Set.of(FundsHeld, Rejected), PaymentStates.of(Initiated).allowedNext());
        assertEquals(Set.of(SentToBiller), PaymentStates.of(FundsHeld).allowedNext());
        assertEquals(Set.of(Completed, Failed, Unknown), PaymentStates.of(SentToBiller).allowedNext());
        assertEquals(Set.of(Completed, Failed), PaymentStates.of(Unknown).allowedNext());
        assertEquals(Set.of(Refunded), PaymentStates.of(Failed).allowedNext());
    }

    @Test
    void completedRejectedAndRefundedAreFinal() {
        assertTrue(PaymentStates.of(Completed).isFinal());
        assertTrue(PaymentStates.of(Rejected).isFinal());
        assertTrue(PaymentStates.of(Refunded).isFinal());
        assertFalse(PaymentStates.of(Unknown).isFinal());
    }

    @Test
    void unknownCanNeverMoveDirectlyToRefunded() {
        assertFalse(PaymentStates.of(Unknown).canMoveTo(Refunded));
    }

    @Test
    void everyStatusIsRegistered() {
        for (PaymentStatus status : PaymentStatus.values()) {
            assertEquals(status, PaymentStates.of(status).status());
        }
    }
}
