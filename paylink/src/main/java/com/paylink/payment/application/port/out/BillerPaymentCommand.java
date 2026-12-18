
package com.paylink.payment.application.port.out;

import java.math.BigDecimal;

public record BillerPaymentCommand(
        String paymentReference,
        String billerCode,
        String serviceCode,
        BigDecimal amount
) {
}
