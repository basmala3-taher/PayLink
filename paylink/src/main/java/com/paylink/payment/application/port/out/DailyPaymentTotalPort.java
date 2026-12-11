
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface DailyPaymentTotalPort {

    BigDecimal getTotalPaymentsSince(
            Long customerId,
            LocalDateTime startOfDay
    );
}
