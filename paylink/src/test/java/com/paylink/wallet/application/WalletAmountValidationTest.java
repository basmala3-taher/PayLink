package com.paylink.wallet.application;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class WalletAmountValidationTest {

    @Test
    void rejectsZeroAndNegativeTopups() {
        assertThrows(IllegalArgumentException.class, () -> WalletService.requirePositive(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> WalletService.requirePositive(new BigDecimal("-1.00")));
    }

    @Test
    void rejectsMoreThanTwoDecimalPlaces() {
        assertThrows(IllegalArgumentException.class, () -> WalletService.requirePositive(new BigDecimal("1.001")));
    }

    @Test
    void acceptsValidMoney() {
        assertDoesNotThrow(() -> WalletService.requirePositive(new BigDecimal("10.25")));
    }
}
