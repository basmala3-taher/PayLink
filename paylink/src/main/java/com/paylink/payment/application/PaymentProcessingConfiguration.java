package com.paylink.payment.application;

import com.paylink.payment.fraud.PaymentLimitRule;
import com.paylink.payment.fraud.VelocityRule;
import com.paylink.settings.RuntimeSettingService;
import com.paylink.payment.retry.RetryPolicy;
import com.paylink.payment.state.PaymentStateMachine;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

@Configuration
@EnableScheduling
public class PaymentProcessingConfiguration {
    /** Spring Boot 4 uses Jackson 3 by default; PaymentService stores responses with Jackson 2. */
    @Bean
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper paymentObjectMapper() { return new ObjectMapper(); }

    @Bean public PaymentStateMachine paymentStateMachine() { return new PaymentStateMachine(); }

    @Bean public PaymentLimitRule paymentLimitRule(
            @Value("${paylink.payment.minimum-amount:5.00}") BigDecimal minimum,
            @Value("${paylink.payment.maximum-amount:10000.00}") BigDecimal maximum,
            @Value("${paylink.payment.basic-daily-limit:5000.00}") BigDecimal basic,
            @Value("${paylink.payment.verified-daily-limit:30000.00}") BigDecimal verified, RuntimeSettingService runtime) {
        return new PaymentLimitRule(minimum, maximum, basic, verified, key -> runtime.decimal(key, switch(key) { case "limit.minimum-amount" -> minimum; case "limit.maximum-amount" -> maximum; case "limit.basic-daily" -> basic; default -> verified; }));
    }

    @Bean public VelocityRule velocityRule(
            @Value("${paylink.payment.velocity.max-payments:5}") int maxPayments,
            @Value("${paylink.payment.velocity.window-seconds:60}") int windowSeconds,
            @Value("${paylink.payment.velocity.block-minutes:10}") int blockMinutes) {
        return new VelocityRule(maxPayments, windowSeconds, blockMinutes);
    }

    @Bean public RetryPolicy retryPolicy(
            @Value("${paylink.payment.retry.delay-1:1m}") Duration first,
            @Value("${paylink.payment.retry.delay-2:5m}") Duration second,
            @Value("${paylink.payment.retry.delay-3:15m}") Duration third) {
        return new RetryPolicy(List.of(first, second, third));
    }

    @Bean public PaymentReferenceGenerator paymentReferenceGenerator() {
        return new PaymentReferenceGenerator();
    }
}
