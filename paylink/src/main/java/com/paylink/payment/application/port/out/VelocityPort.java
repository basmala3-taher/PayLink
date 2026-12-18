
package com.paylink.payment.application.port.out;

import java.time.LocalDateTime;

public interface VelocityPort {

    int countPaymentsSince(
            Long customerId,
            LocalDateTime since
    );

    LocalDateTime findBlockedUntil(Long customerId);

    void blockCustomer(
            Long customerId,
            LocalDateTime blockedUntil
    );
}
