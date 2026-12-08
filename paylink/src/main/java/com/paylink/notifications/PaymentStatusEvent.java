package com.paylink.notifications;

public record PaymentStatusEvent(
        long paymentId,
        long customerId,
        String customerPhone,
        String status,
        String reason) {
}