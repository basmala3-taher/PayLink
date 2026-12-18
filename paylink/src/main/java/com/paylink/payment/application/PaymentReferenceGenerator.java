
package com.paylink.payment.application;

import java.util.UUID;

public class PaymentReferenceGenerator {

    public String generate() {
        return "PAY-" + UUID.randomUUID();
    }
}
