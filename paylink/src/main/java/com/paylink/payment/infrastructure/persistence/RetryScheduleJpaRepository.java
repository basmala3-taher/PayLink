package com.paylink.payment.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RetryScheduleJpaRepository
        extends JpaRepository<RetryScheduleEntity, Long> {

    List<RetryScheduleEntity> findByNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
            LocalDateTime currentTime
    );

    Optional<RetryScheduleEntity> findByPaymentIdAndAttemptNumber(
            Integer paymentId,
            Integer attemptNumber
    );

    @Transactional
    void deleteByPaymentId(Integer paymentId);
}
