
package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.application.port.out.PaymentRepositoryPort;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class PaymentRepositoryAdapter implements PaymentRepositoryPort {

    private final PaymentJpaRepository repository;

    public PaymentRepositoryAdapter(PaymentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Payment save(Payment payment) {
        PaymentEntity entity = toEntity(payment);

        PaymentEntity savedEntity = repository.save(entity);

        return toDomain(savedEntity);
    }

    @Override
    public Optional<Payment> findByReference(String reference) {
        return repository.findByReference(reference)
                .map(this::toDomain);
    }

    @Override
    public void deleteByReference(String reference) {
        repository.findByReference(reference).ifPresent(repository::delete);
    }

    private PaymentEntity toEntity(Payment payment) {
        PaymentEntity entity = new PaymentEntity();

        if (payment.getPaymentId() != null) {
            entity.setPaymentId(Math.toIntExact(payment.getPaymentId()));
        }

        entity.setCustomerId(Math.toIntExact(payment.getCustomerId()));
        entity.setAgentId(
                payment.getAgentId() == null
                        ? null
                        : Math.toIntExact(payment.getAgentId())
        );
        entity.setServiceId(Math.toIntExact(payment.getServiceId()));
        entity.setChannel(payment.getChannel());
        entity.setAmount(payment.getAmount());
        entity.setFee(payment.getFee());
        entity.setTotalAmount(payment.getTotalAmount());
        entity.setStatus(payment.getStatus());
        entity.setReference(payment.getReference());
        entity.setCreatedAt(payment.getCreatedAt());
        entity.setBillerReference(payment.getBillerReference());
        entity.setHoldReference(payment.getHoldReference());

        return entity;
    }

    private Payment toDomain(PaymentEntity entity) {
        Payment payment = new Payment(
                entity.getCustomerId().longValue(),
                entity.getAgentId() == null
                        ? null
                        : entity.getAgentId().longValue(),
                entity.getServiceId().longValue(),
                entity.getChannel(),
                entity.getAmount(),
                entity.getFee(),
                entity.getTotalAmount(),
                entity.getReference(),
                entity.getCreatedAt()
        );

        if (entity.getPaymentId() != null) {
            payment.assignPaymentId(entity.getPaymentId().longValue());
        }

        payment.setBillerReference(entity.getBillerReference());
        payment.setHoldReference(entity.getHoldReference());

        if (entity.getStatus() != PaymentStatus.Initiated) {
            payment.updateStatus(entity.getStatus());
        }

        return payment;
    }
}
