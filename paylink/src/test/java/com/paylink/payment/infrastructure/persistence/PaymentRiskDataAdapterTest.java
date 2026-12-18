package com.paylink.payment.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.paylink.payment.fraud.VerificationLevel;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class PaymentRiskDataAdapterTest {

    @Test
    void usesPersistedVerificationLevelInsteadOfCallerSuppliedFallback() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        PaymentJpaRepository payments = mock(PaymentJpaRepository.class);
        when(jdbc.queryForObject(anyString(), eq(String.class), eq(15)))
                .thenReturn("Basic");

        PaymentRiskDataAdapter adapter = new PaymentRiskDataAdapter(payments, jdbc);

        assertEquals(VerificationLevel.BASIC,
                adapter.getVerificationLevel(15L, VerificationLevel.VERIFIED));
    }
}
