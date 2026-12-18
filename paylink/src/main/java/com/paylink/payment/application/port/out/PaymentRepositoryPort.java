
package com.paylink.payment.application.port.out;

import com.paylink.payment.domain.Payment;

import java.util.Optional;

public interface PaymentRepositoryPort {

    Payment save(Payment payment);

    Optional<Payment> findByReference(String reference);

    void deleteByReference(String reference);
}
