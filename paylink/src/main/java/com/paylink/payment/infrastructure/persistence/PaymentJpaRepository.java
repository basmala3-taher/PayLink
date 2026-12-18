
package com.paylink.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

import java.util.Optional;

public interface PaymentJpaRepository
        extends JpaRepository<PaymentEntity, Integer> {

    Optional<PaymentEntity> findByReference(String reference);

    Optional<PaymentEntity> findByBillerReference(String billerReference);

    java.util.List<PaymentEntity> findByCustomerIdAndCreatedAtGreaterThanEqual(
            Integer customerId, java.time.LocalDateTime startOfDay);

    long countByCustomerIdAndCreatedAtGreaterThanEqual(
            Integer customerId, java.time.LocalDateTime since);

    @Query("select coalesce(sum(p.amount), 0) from PaymentEntity p "
            + "where p.customerId = :customerId and p.createdAt >= :since "
            + "and p.status in (com.paylink.payment.domain.PaymentStatus.Completed, "
            + "com.paylink.payment.domain.PaymentStatus.FundsHeld, "
            + "com.paylink.payment.domain.PaymentStatus.SentToBiller, "
            + "com.paylink.payment.domain.PaymentStatus.Unknown)")
    BigDecimal sumCountedPaymentAmountsSince(@Param("customerId") Integer customerId,
                                        @Param("since") java.time.LocalDateTime since);
}
