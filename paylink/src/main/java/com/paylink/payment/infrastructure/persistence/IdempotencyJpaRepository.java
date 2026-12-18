
package com.paylink.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyJpaRepository
        extends JpaRepository<IdempotencyEntity, Integer> {

    Optional<IdempotencyEntity>
    findByCustomerIdAndOperationAndIdempotencyKey(
            Integer customerId,
            String operation,
            String idempotencyKey
    );

    Optional<IdempotencyEntity> findByPaymentId(Integer paymentId);
}

