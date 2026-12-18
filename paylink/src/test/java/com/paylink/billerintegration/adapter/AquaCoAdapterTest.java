package com.paylink.billerintegration.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.paylink.payment.application.port.out.BillerOutcome;
import org.junit.jupiter.api.Test;

class AquaCoAdapterTest {
    @Test
    void aquaCoRefusalPreservesFailureCodeAndReason() {
        String response = "<PaymentResponse><status>FAILED</status>"
                + "<billerReference>AQ-123</billerReference>"
                + "<reasonCode>AQUACO_LIMIT</reasonCode>"
                + "<reasonMessage>Amount exceeds AquaCo limit</reasonMessage></PaymentResponse>";

        var result = AquaCoAdapter.parse(response, "PAY-123");

        assertEquals(BillerOutcome.FAILED, result.outcome());
        assertEquals("AQ-123", result.billerReference());
        assertEquals("AQUACO_LIMIT", result.reasonCode());
        assertEquals("Amount exceeds AquaCo limit", result.reasonMessage());
    }

    @Test
    void malformedXmlDoesNotPretendThePaymentFailedOrSucceeded() {
        var result = AquaCoAdapter.parse("<PaymentResponse><status>FAILED", "PAY-123");
        assertEquals(BillerOutcome.UNKNOWN, result.outcome());
        assertEquals("AQUACO_INVALID_RESPONSE", result.reasonCode());
    }
}
