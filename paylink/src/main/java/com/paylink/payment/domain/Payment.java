
package com.paylink.payment.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

public class Payment {

    private Long paymentId;

    private final Long customerId;
    private final Long agentId;
    private final Long serviceId;

    private final String channel;

    private final BigDecimal amount;
    private final BigDecimal fee;
    private final BigDecimal totalAmount;

    private PaymentStatus status;
    private String holdReference;
    private String billerReference;

    private final String reference;
    private final LocalDateTime createdAt;

    public Payment(
            Long customerId,
            Long agentId,
            Long serviceId,
            String channel,
            BigDecimal amount,
            BigDecimal fee,
            BigDecimal totalAmount,
            String reference
    ) {
        this(
                customerId,
                agentId,
                serviceId,
                channel,
                amount,
                fee,
                totalAmount,
                reference,
                LocalDateTime.now(ZoneOffset.UTC)
        );
    }

    public Payment(
            Long customerId,
            Long agentId,
            Long serviceId,
            String channel,
            BigDecimal amount,
            BigDecimal fee,
            BigDecimal totalAmount,
            String reference,
            LocalDateTime createdAt
    ) {

        this.customerId = Objects.requireNonNull(
                customerId, "Customer ID is required"
        );

        this.serviceId = Objects.requireNonNull(
                serviceId, "Service ID is required"
        );

        if (customerId <= 0 || serviceId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID and Service ID must be greater than zero"
            );
        }

        if (agentId != null && agentId <= 0) {
            throw new IllegalArgumentException(
                    "Agent ID must be greater than zero"
            );
        }

        this.agentId = agentId;

        this.channel = Objects.requireNonNull(
                channel, "Channel is required"
        ).trim();

        if (this.channel.isBlank()) {
            throw new IllegalArgumentException(
                    "Channel cannot be empty"
            );
        }

        this.amount = Objects.requireNonNull(
                amount, "Amount is required"
        );

        this.fee = Objects.requireNonNull(
                fee, "Fee is required"
        );

        this.totalAmount = Objects.requireNonNull(
                totalAmount, "Total amount is required"
        );

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Payment fee cannot be negative"
            );
        }

        if (totalAmount.compareTo(amount.add(fee)) != 0) {
            throw new IllegalArgumentException(
                    "Total amount must equal amount plus fee"
            );
        }

        this.reference = Objects.requireNonNull(
                reference, "Payment reference is required"
        ).trim();

        if (this.reference.isBlank()) {
            throw new IllegalArgumentException(
                    "Payment reference cannot be empty"
            );
        }

        this.createdAt = Objects.requireNonNull(
                createdAt, "Creation date is required"
        );

        this.status = PaymentStatus.Initiated;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public void assignPaymentId(Long paymentId) {

        if (this.paymentId != null) {
            throw new IllegalStateException(
                    "Payment ID has already been assigned"
            );
        }

        Objects.requireNonNull(
                paymentId, "Payment ID is required"
        );

        if (paymentId <= 0) {
            throw new IllegalArgumentException(
                    "Payment ID must be greater than zero"
            );
        }

        this.paymentId = paymentId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getAgentId() {
        return agentId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getChannel() {
        return channel;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public void updateStatus(PaymentStatus status) {
        this.status = Objects.requireNonNull(
                status, "Payment status is required"
        );
    }

    public String getHoldReference() { return holdReference; }

    public void setHoldReference(String holdReference) {
        this.holdReference = holdReference;
    }

    public String getBillerReference() { return billerReference; }

    public void setBillerReference(String billerReference) {
        this.billerReference = billerReference;
    }

    public String getReference() {
        return reference;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
