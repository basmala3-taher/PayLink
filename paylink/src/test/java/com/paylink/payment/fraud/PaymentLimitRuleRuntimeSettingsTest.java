package com.paylink.payment.fraud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PaymentLimitRuleRuntimeSettingsTest {
    @Test void readsUpdatedLimitsFromRuntimeProviderOnEachEvaluation() {
        Map<String, BigDecimal> settings = new java.util.concurrent.ConcurrentHashMap<>();
        settings.put("limit.minimum-amount", new BigDecimal("5.00"));
        settings.put("limit.maximum-amount", new BigDecimal("10000.00"));
        settings.put("limit.basic-daily", new BigDecimal("5000.00"));
        settings.put("limit.verified-daily", new BigDecimal("30000.00"));
        PaymentLimitRule rule = new PaymentLimitRule(new BigDecimal("5"), new BigDecimal("10000"),
                new BigDecimal("5000"), new BigDecimal("30000"), settings::get);
        assertEquals(FraudDecision.PASSED, rule.evaluate(VerificationLevel.BASIC,
                new BigDecimal("100"), BigDecimal.ZERO).decision());
        settings.put("limit.basic-daily", new BigDecimal("50.00"));
        assertEquals(FraudDecision.BLOCKED, rule.evaluate(VerificationLevel.BASIC,
                new BigDecimal("100"), BigDecimal.ZERO).decision());
    }
}
