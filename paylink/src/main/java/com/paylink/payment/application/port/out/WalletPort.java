
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;

public interface WalletPort {

    WalletHoldResult holdFunds(
            Long customerId,
            BigDecimal amount,
            String paymentReference
    );

    void confirmHold(String holdReference);

    void releaseHold(String holdReference);
}
