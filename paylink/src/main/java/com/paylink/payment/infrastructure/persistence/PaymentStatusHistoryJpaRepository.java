
package com.paylink.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentStatusHistoryJpaRepository
        extends JpaRepository<PaymentStatusHistoryEntity, Long> {

    List<PaymentStatusHistoryEntity> findByPaymentIdOrderByChangedAtAsc(
            Integer paymentId
    );
}

