
package com.paylink.payment.application.port.out;

public record BillerPaymentResult(
        BillerOutcome outcome,
        String billerReference,
        String reasonCode,
        String reasonMessage
) {
}
