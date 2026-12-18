
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;
import java.util.Objects;

public record FeeQuote(
        BigDecimal fee,
        BigDecimal totalAmount,
        String currency
) {
    public FeeQuote {
        Objects.requireNonNull(fee, "Fee is required");
        Objects.requireNonNull(totalAmount, "Total amount is required");
        Objects.requireNonNull(currency, "Currency is required");

        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Fee cannot be negative");
        }

        if (totalAmount.compareTo(fee) < 0) {
            throw new IllegalArgumentException(
                    "Total amount cannot be less than the fee"
            );
        }

        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Total amount must be greater than zero"
            );
        }

        currency = currency.trim().toUpperCase();

        if (currency.isBlank()) {
            throw new IllegalArgumentException("Currency cannot be blank");
        }
    }
}
