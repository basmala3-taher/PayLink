package com.paylink.payment.api;

import com.paylink.payment.application.port.out.BillerOutcome;
import com.paylink.payment.application.port.out.BillerPaymentResult;
import jakarta.validation.constraints.NotNull;

public record BillerCallbackRequest(
        @NotNull BillerOutcome outcome,
        String billerReference,
        String reasonCode,
        String reasonMessage
) {
    public BillerPaymentResult toResult() {
        return new BillerPaymentResult(outcome, billerReference, reasonCode, reasonMessage);
    }
}
