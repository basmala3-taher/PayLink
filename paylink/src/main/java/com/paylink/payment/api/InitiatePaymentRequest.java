package com.paylink.payment.api;

import com.paylink.payment.application.dto.InitiatePaymentCommand;
import com.paylink.payment.fraud.VerificationLevel;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record InitiatePaymentRequest(
        @NotNull @Positive Long customerId,
        @Positive Long agentId,
        @NotNull @Positive Long serviceId,
        @NotBlank String channel,
        @NotBlank String billerCode,
        @NotBlank String serviceCode,
        @NotNull @DecimalMin("0.01") BigDecimal amount
) {
    public InitiatePaymentCommand toCommand(String idempotencyKey) {
        // The persisted account verification level is loaded by PaymentService.
        return new InitiatePaymentCommand(customerId, agentId, serviceId, channel,
                billerCode, serviceCode, amount, idempotencyKey, VerificationLevel.BASIC);
    }
}
