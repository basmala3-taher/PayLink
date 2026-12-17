package com.paylink;

import com.paylink.payment.application.PaymentReferenceGenerator;
import com.paylink.payment.application.port.out.*;
import com.paylink.payment.fraud.PaymentLimitRule;
import com.paylink.payment.fraud.VelocityRule;
import com.paylink.payment.retry.RetryPolicy;
import com.paylink.payment.retry.RetrySchedulePort;
import com.paylink.payment.state.PaymentStateMachine;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class PaylinkApplicationTests {

	@MockitoBean
	private ObjectMapper objectMapper;
	
    // External service ports
    @MockitoBean
    private WalletPort walletPort;

    
    @MockitoBean
    private FeeQuotePort feeQuotePort;

    // Payment persistence ports
    @MockitoBean
    private PaymentRepositoryPort paymentRepositoryPort;

    @MockitoBean
    private IdempotencyPort idempotencyPort;

    @MockitoBean
    private PaymentStatusHistoryPort paymentStatusHistoryPort;

    // Fraud and limits ports
    @MockitoBean
    private VelocityPort velocityPort;

    @MockitoBean
    private DailyPaymentTotalPort dailyPaymentTotalPort;

    // Events
    @MockitoBean
    private PaymentEventPublisher paymentEventPublisher;

    // Retry
    @MockitoBean
    private RetrySchedulePort retrySchedulePort;

    // Domain and application dependencies
    @MockitoBean
    private PaymentStateMachine paymentStateMachine;

    @MockitoBean
    private PaymentLimitRule paymentLimitRule;

    @MockitoBean
    private VelocityRule velocityRule;

    @MockitoBean
    private RetryPolicy retryPolicy;

    @MockitoBean
    private PaymentReferenceGenerator referenceGenerator;

    @Test
    void contextLoads() {
    }
}
