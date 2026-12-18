package com.paylink.payment.application.port.out;

import java.time.LocalDateTime;
import java.util.List;

public interface PaymentStatusHistoryPort {

    void recordStatusChange(Long paymentId, String previousStatus, String newStatus, String reason);

    /**
     * Returns the recorded history for a payment. The default keeps the port
     * functional-interface compatible for legacy callers that only record changes.
     * Persistence adapters should override this method to provide stored history.
     */
    default List<PaymentStatusHistoryEntry> findByPaymentId(Long paymentId) {
        return List.of();
    }

    record PaymentStatusHistoryEntry(
            Long historyId,
            String previousStatus,
            String newStatus,
            LocalDateTime changedAt,
            String reason
    ) {}
}
