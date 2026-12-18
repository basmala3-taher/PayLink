
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;

public interface WalletPort {

    WalletHoldResult holdFunds(
            Long customerId,
            BigDecimal amount,
            String paymentReference
    );

    /** Uses the agent wallet for an agent-assisted payment; defaults preserve simple test adapters. */
    default WalletHoldResult holdFunds(Long customerId, Long agentId, BigDecimal amount,
                                       String paymentReference) {
        return holdFunds(customerId, amount, paymentReference);
    }

    void confirmHold(String holdReference);

    void releaseHold(String holdReference);
}
