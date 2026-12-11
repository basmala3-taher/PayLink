package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.application.port.out.PaymentStatusHistoryPort;
import com.paylink.payment.application.port.out.PaymentStatusHistoryPort.PaymentStatusHistoryEntry;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public class PaymentStatusHistoryAdapter implements PaymentStatusHistoryPort {

    private final PaymentStatusHistoryJpaRepository repository;

    public PaymentStatusHistoryAdapter(PaymentStatusHistoryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void recordStatusChange(Long paymentId, String previousStatus, String newStatus, String reason) {
        PaymentStatusHistoryEntity entity = new PaymentStatusHistoryEntity();
        entity.setPaymentId(Math.toIntExact(paymentId));
        entity.setPreviousStatus(previousStatus);
        entity.setNewStatus(newStatus);
        entity.setChangedAt(LocalDateTime.now());
        entity.setReason(reason);
        repository.save(entity);
    }

    @Override
    public List<PaymentStatusHistoryEntry> findByPaymentId(Long paymentId) {
        return repository.findByPaymentIdOrderByChangedAtAsc(Math.toIntExact(paymentId))
                .stream()
                .map(row -> new PaymentStatusHistoryEntry(
                        row.getHistoryId(), row.getPreviousStatus(), row.getNewStatus(),
                        row.getChangedAt(), row.getReason()))
                .toList();
    }
}
