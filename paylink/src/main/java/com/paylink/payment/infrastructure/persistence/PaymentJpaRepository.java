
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

    @Query("select coalesce(sum(p.totalAmount), 0) from PaymentEntity p "
            + "where p.customerId = :customerId and p.createdAt >= :since "
            + "and p.status <> com.paylink.payment.domain.PaymentStatus.Rejected")
    BigDecimal sumNonRejectedTotalSince(@Param("customerId") Integer customerId,
                                        @Param("since") java.time.LocalDateTime since);
}
