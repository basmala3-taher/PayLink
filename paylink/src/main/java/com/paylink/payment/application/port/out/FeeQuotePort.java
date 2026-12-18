
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;
import java.time.Instant;

public interface FeeQuotePort {

    FeeQuote quote(
            String serviceCode,
            BigDecimal amount,
            String billerCode,
            Instant requestedAt
    );
}
