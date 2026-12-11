
package com.paylink.payment.application.port.out;

import com.paylink.payment.idempotency.IdempotencyRecord;

import java.util.Optional;

public interface IdempotencyPort {

    Optional<IdempotencyRecord> findByKey(
            Long customerId,
            String operation,
            String idempotencyKey
    );

    IdempotencyRecord save(IdempotencyRecord record);

    void updateOriginalResponse(Long customerId, String operation, String key, String response);
}
