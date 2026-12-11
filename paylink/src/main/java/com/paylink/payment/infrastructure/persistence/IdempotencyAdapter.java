
package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.application.port.out.IdempotencyPort;
import com.paylink.payment.idempotency.IdempotencyRecord;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public class IdempotencyAdapter implements IdempotencyPort {

    private static final String OPERATION = "INITIATE_PAYMENT";

    private final IdempotencyJpaRepository repository;
    private final PaymentJpaRepository paymentRepository;

    public IdempotencyAdapter(
            IdempotencyJpaRepository repository,
            PaymentJpaRepository paymentRepository
    ) {
        this.repository = repository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    public Optional<IdempotencyRecord> findByKey(
            Long customerId,
            String operation,
            String idempotencyKey
    ) {
        return repository
                .findByCustomerIdAndOperationAndIdempotencyKey(
                        Math.toIntExact(customerId),
                        operation,
                        idempotencyKey
                )
                .map(this::toDomain);
    }

    @Override
    public void updateOriginalResponse(Long customerId, String operation,
                                       String key, String response) {
        IdempotencyEntity entity = repository
                .findByCustomerIdAndOperationAndIdempotencyKey(
                        Math.toIntExact(customerId), operation, key)
                .orElseThrow(() -> new IllegalArgumentException("Idempotency reservation not found"));
        entity.setResponse(response);
        repository.save(entity);
    }

    @Override
    public IdempotencyRecord save(IdempotencyRecord record) {

        PaymentEntity payment = paymentRepository
                .findByReference(record.paymentReference())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment not found: " + record.paymentReference()
                ));

        IdempotencyEntity entity = new IdempotencyEntity();

        entity.setIdempotencyKey(record.idempotencyKey());
        entity.setCustomerId(Math.toIntExact(record.customerId()));
        entity.setOperation(record.operation());
        entity.setRequestFingerprint(record.requestFingerprint());
        entity.setPaymentId(payment.getPaymentId());
        entity.setResponse(record.originalResponse());
        entity.setCreatedAt(
                record.createdAt() != null
                        ? record.createdAt()
                        : LocalDateTime.now()
        );

        return toDomain(repository.save(entity));
    }

    private IdempotencyRecord toDomain(IdempotencyEntity entity) {

        PaymentEntity payment = paymentRepository
                .findById(entity.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found for idempotency record"
                ));

        return new IdempotencyRecord(
                entity.getIdempotencyKey(),
                entity.getCustomerId().longValue(),
                entity.getOperation(),
                entity.getRequestFingerprint(),
                payment.getReference(),
                entity.getResponse(),
                entity.getCreatedAt()
        );
    }
}
