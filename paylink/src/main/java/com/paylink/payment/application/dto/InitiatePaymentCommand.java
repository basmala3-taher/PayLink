package com.paylink.payment.application.dto;

import com.paylink.payment.fraud.VerificationLevel;

import java.math.BigDecimal;
import java.util.Objects;

public record InitiatePaymentCommand(
        Long customerId,
        Long agentId,
        Long serviceId,
        String channel,
        String billerCode,
        String serviceCode,
        BigDecimal amount,
        String idempotencyKey,
        VerificationLevel verificationLevel
) {
    public InitiatePaymentCommand {

        Objects.requireNonNull(customerId, "Customer ID is required");
        Objects.requireNonNull(serviceId, "Service ID is required");
        Objects.requireNonNull(channel, "Channel is required");
        Objects.requireNonNull(billerCode, "Biller code is required");
        Objects.requireNonNull(serviceCode, "Service code is required");
        Objects.requireNonNull(amount, "Amount is required");
        Objects.requireNonNull(idempotencyKey, "Idempotency key is required");
        Objects.requireNonNull(verificationLevel, "Verification level is required");

        if (customerId <= 0) {
            throw new IllegalArgumentException("Customer ID must be positive");
        }

        if (serviceId <= 0) {
            throw new IllegalArgumentException("Service ID must be positive");
        }

        if (agentId != null && agentId <= 0) {
            throw new IllegalArgumentException("Agent ID must be positive");
        }

        if (channel.isBlank()) {
            throw new IllegalArgumentException("Channel cannot be blank");
        }

        if (billerCode.isBlank()) {
            throw new IllegalArgumentException("Biller code cannot be blank");
        }

        if (serviceCode.isBlank()) {
            throw new IllegalArgumentException("Service code cannot be blank");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        if (idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency key cannot be blank");
        }

        channel = channel.trim();
        billerCode = billerCode.trim();
        serviceCode = serviceCode.trim();
        idempotencyKey = idempotencyKey.trim();
    }
}
