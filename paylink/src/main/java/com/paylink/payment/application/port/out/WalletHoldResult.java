package com.paylink.payment.application.port.out;

import java.util.Objects;

public record WalletHoldResult(
        boolean accepted,
        String holdReference,
        String reason
) {
    public WalletHoldResult {
        if (accepted) {
            Objects.requireNonNull(
                    holdReference,
                    "Hold reference is required when funds are accepted"
            );

            if (holdReference.isBlank()) {
                throw new IllegalArgumentException(
                        "Hold reference cannot be blank"
                );
            }
        }
    }
}
