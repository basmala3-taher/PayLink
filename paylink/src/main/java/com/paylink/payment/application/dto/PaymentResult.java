
package com.paylink.payment.application.dto;

import com.paylink.payment.domain.PaymentStatus;

import java.math.BigDecimal;

public record PaymentResult(
        Long paymentId,
        String paymentReference,
        PaymentStatus status,
        BigDecimal amount,
        BigDecimal fee,
        BigDecimal totalAmount,
        String message
) {
}
