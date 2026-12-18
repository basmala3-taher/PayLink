
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.paylink.payment.fraud.VerificationLevel;

public interface DailyPaymentTotalPort {

    BigDecimal getTotalPaymentsSince(
            Long customerId,
            LocalDateTime startOfDay
    );

    /** Returns the persisted account level; lightweight test adapters may use the supplied fallback. */
    default VerificationLevel getVerificationLevel(Long customerId, VerificationLevel fallback) {
        return fallback;
    }
}
