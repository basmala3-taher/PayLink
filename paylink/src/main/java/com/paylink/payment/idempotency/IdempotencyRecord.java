
package com.paylink.payment.idempotency;

import java.time.LocalDateTime;
import java.util.Objects;

public record IdempotencyRecord(
        String idempotencyKey,
        Long customerId,
        String operation,
        String requestFingerprint,
        String paymentReference,
        String originalResponse,
        LocalDateTime createdAt
) {
    public IdempotencyRecord {

        Objects.requireNonNull(idempotencyKey, "Idempotency key is required");
        Objects.requireNonNull(customerId, "Customer ID is required");
        Objects.requireNonNull(operation, "Operation is required");
        Objects.requireNonNull(requestFingerprint, "Request fingerprint is required");
        Objects.requireNonNull(paymentReference, "Payment reference is required");
        Objects.requireNonNull(originalResponse, "Original response is required");
        Objects.requireNonNull(createdAt, "Creation date is required");

        if (idempotencyKey.isBlank()
                || operation.isBlank()
                || requestFingerprint.isBlank()
                || paymentReference.isBlank()
                || originalResponse.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency record fields cannot be blank"
            );
        }

        if (customerId <= 0) {
            throw new IllegalArgumentException(
                    "Customer ID must be positive"
            );
        }

        idempotencyKey = idempotencyKey.trim();
        operation = operation.trim();
        requestFingerprint = requestFingerprint.trim();
        paymentReference = paymentReference.trim();
    }
}
