
package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.retry.RetrySchedule;
import com.paylink.payment.retry.RetrySchedulePort;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class RetryScheduleAdapter implements RetrySchedulePort {

    private final RetryScheduleJpaRepository retryRepository;
    private final PaymentJpaRepository paymentRepository;

    public RetryScheduleAdapter(
            RetryScheduleJpaRepository retryRepository,
            PaymentJpaRepository paymentRepository
    ) {
        this.retryRepository = retryRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    public void schedule(RetrySchedule schedule) {

        PaymentEntity payment = paymentRepository
                .findByReference(schedule.paymentReference())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment not found: " + schedule.paymentReference()
                ));

        RetryScheduleEntity entity = new RetryScheduleEntity();

        entity.setPaymentId(payment.getPaymentId());
        entity.setAttemptNumber(schedule.attemptNumber());
        entity.setNextRetryAt(schedule.nextRetryAt());
        entity.setCreatedAt(LocalDateTime.now());

        retryRepository.save(entity);
    }

    @Override
    public List<RetrySchedule> findDueRetries(LocalDateTime currentTime) {

        return retryRepository
                .findByNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
                        currentTime
                )
                .stream()
                .map(entity -> {
                    PaymentEntity payment = paymentRepository
                            .findById(entity.getPaymentId())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Payment not found for retry"
                            ));

                    return new RetrySchedule(
                            payment.getReference(),
                            entity.getAttemptNumber(),
                            entity.getNextRetryAt()
                    );
                })
                .toList();
    }

    @Override
    public void removeAttempt(String paymentReference, int attemptNumber) {
        paymentRepository.findByReference(paymentReference).ifPresent(payment ->
                retryRepository.findByPaymentIdAndAttemptNumber(
                        payment.getPaymentId(), attemptNumber
                ).ifPresent(retryRepository::delete));
    }

    @Override
    public void remove(String paymentReference) {

        paymentRepository.findByReference(paymentReference)
                .ifPresent(payment ->
                        retryRepository.deleteByPaymentId(
                                payment.getPaymentId()
                        )
                );
    }
}
