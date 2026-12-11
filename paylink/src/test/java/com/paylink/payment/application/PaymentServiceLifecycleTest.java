package com.paylink.payment.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paylink.payment.application.dto.InitiatePaymentCommand;
import com.paylink.payment.application.dto.PaymentResult;
import com.paylink.payment.application.port.out.*;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.fraud.PaymentLimitRule;
import com.paylink.payment.fraud.VerificationLevel;
import com.paylink.payment.fraud.VelocityRule;
import com.paylink.payment.idempotency.IdempotencyRecord;
import com.paylink.payment.retry.RetryPolicy;
import com.paylink.payment.retry.RetrySchedule;
import com.paylink.payment.retry.RetrySchedulePort;
import com.paylink.payment.state.PaymentStateMachine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentServiceLifecycleTest {
    private WalletPort wallet;
    private BillerPaymentPort biller;
    private FeeQuotePort fees;
    private PaymentRepositoryPort payments;
    private IdempotencyPort idempotency;
    private VelocityPort velocity;
    private DailyPaymentTotalPort dailyTotals;
    private PaymentEventPublisher events;
    private RetrySchedulePort retries;
    private PaymentStatusHistoryPort history;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        wallet = mock(WalletPort.class);
        biller = mock(BillerPaymentPort.class);
        fees = mock(FeeQuotePort.class);
        payments = mock(PaymentRepositoryPort.class);
        idempotency = mock(IdempotencyPort.class);
        velocity = mock(VelocityPort.class);
        dailyTotals = mock(DailyPaymentTotalPort.class);
        events = mock(PaymentEventPublisher.class);
        retries = mock(RetrySchedulePort.class);
        history = mock(PaymentStatusHistoryPort.class);

        when(idempotency.findByKey(anyLong(), anyString(), anyString())).thenReturn(Optional.empty());
        when(velocity.findBlockedUntil(anyLong())).thenReturn(null);
        when(velocity.countPaymentsSince(anyLong(), any())).thenReturn(0);
        when(dailyTotals.getTotalPaymentsSince(anyLong(), any())).thenReturn(BigDecimal.ZERO);
        when(fees.quote(anyString(), any(), anyString(), any()))
                .thenReturn(new FeeQuote(new BigDecimal("2.50"), new BigDecimal("102.50"), "EGP"));
        when(payments.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            if (payment.getPaymentId() == null) payment.assignPaymentId(101L);
            return payment;
        });
        when(idempotency.save(any(IdempotencyRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentReferenceGenerator referenceGenerator = mock(PaymentReferenceGenerator.class);
        when(referenceGenerator.generate()).thenReturn("PAY-TEST-101");
        service = new PaymentService(wallet, biller, fees, payments, idempotency,
                velocity, dailyTotals, events, new PaymentStateMachine(),
                new PaymentLimitRule(), new VelocityRule(), retries,
                new RetryPolicy(), referenceGenerator, new ObjectMapper(), history);
    }

    @Test
    void completesPaymentWhenWalletAndBillerSucceed() {
        when(wallet.holdFunds(eq(10L), eq(new BigDecimal("102.50")), eq("PAY-TEST-101")))
                .thenReturn(new WalletHoldResult(true, "HOLD-1", null));
        when(biller.submit(any(BillerPaymentCommand.class)))
                .thenReturn(new BillerPaymentResult(BillerOutcome.SUCCESS, "BILLER-1", null, null));

        PaymentResult result = service.initiatePayment(command());

        assertEquals(PaymentStatus.Completed, result.status());
        verify(wallet).confirmHold("HOLD-1");
        verify(wallet, never()).releaseHold(anyString());
        verify(biller).submit(any(BillerPaymentCommand.class));
        verify(idempotency).updateOriginalResponse(eq(10L), eq("INITIATE_PAYMENT"), eq("key-101"), anyString());
        verify(retries, never()).schedule(any(RetrySchedule.class));
    }

    @Test
    void rejectsPaymentWhenWalletDeclinesHoldAndDoesNotCallBiller() {
        when(wallet.holdFunds(anyLong(), any(), anyString()))
                .thenReturn(new WalletHoldResult(false, null, "Insufficient balance"));

        PaymentResult result = service.initiatePayment(command());

        assertEquals(PaymentStatus.Rejected, result.status());
        verifyNoInteractions(biller);
        verify(wallet, never()).confirmHold(anyString());
        verify(wallet, never()).releaseHold(anyString());
        verify(idempotency).updateOriginalResponse(eq(10L), eq("INITIATE_PAYMENT"), eq("key-101"), anyString());
    }

    @Test
    void keepsFundsHeldAndSchedulesReconciliationWhenBillerTimesOut() {
        when(wallet.holdFunds(anyLong(), any(), anyString()))
                .thenReturn(new WalletHoldResult(true, "HOLD-2", null));
        when(biller.submit(any(BillerPaymentCommand.class)))
                .thenThrow(new RuntimeException("timeout"));

        PaymentResult result = service.initiatePayment(command());

        assertEquals(PaymentStatus.Unknown, result.status());
        verify(wallet, never()).confirmHold(anyString());
        verify(wallet, never()).releaseHold(anyString());
        verify(retries).schedule(argThat(schedule ->
                schedule.paymentReference().equals("PAY-TEST-101") && schedule.attemptNumber() == 1));
    }

    @Test
    void releasesWalletHoldWhenBillerDefinitivelyFails() {
        when(wallet.holdFunds(anyLong(), any(), anyString()))
                .thenReturn(new WalletHoldResult(true, "HOLD-3", null));
        when(biller.submit(any(BillerPaymentCommand.class)))
                .thenReturn(new BillerPaymentResult(BillerOutcome.FAILED, "BILLER-3", "DECLINED", "Rejected"));

        PaymentResult result = service.initiatePayment(command());

        assertEquals(PaymentStatus.Refunded, result.status());
        verify(wallet).releaseHold("HOLD-3");
        verify(wallet, never()).confirmHold(anyString());
    }

    @Test
    void marksUnknownAndSchedulesRetryWhenWalletConfirmationFailsAfterBillerSuccess() {
        when(wallet.holdFunds(anyLong(), any(), anyString()))
                .thenReturn(new WalletHoldResult(true, "HOLD-4", null));
        when(biller.submit(any(BillerPaymentCommand.class)))
                .thenReturn(new BillerPaymentResult(BillerOutcome.SUCCESS, "BILLER-4", null, null));
        doThrow(new RuntimeException("wallet unavailable")).when(wallet).confirmHold("HOLD-4");

        PaymentResult result = service.initiatePayment(command());

        assertEquals(PaymentStatus.Unknown, result.status());
        verify(retries).schedule(any(RetrySchedule.class));
    }


    @Test
    void blocksSixthPaymentInsideVelocityWindowBeforeWalletOrBillerCalls() {
        when(velocity.countPaymentsSince(eq(10L), any())).thenReturn(5);

        assertThrows(IllegalStateException.class, () -> service.initiatePayment(command()));

        verify(velocity).blockCustomer(eq(10L), any());
        verifyNoInteractions(wallet, biller);
        // Initiated -> Rejected is recorded and the response is stored for idempotent replay.
        verify(history).recordStatusChange(any(), eq("Initiated"), eq("Rejected"), anyString());
        verify(idempotency).updateOriginalResponse(eq(10L), eq("INITIATE_PAYMENT"), eq("key-101"), anyString());
    }

    @Test
    void rejectsPaymentThatWouldExceedBasicDailyLimitBeforeWalletOrBillerCalls() {
        when(dailyTotals.getTotalPaymentsSince(eq(10L), any()))
                .thenReturn(new BigDecimal("4950.00"));

        assertThrows(IllegalArgumentException.class, () -> service.initiatePayment(command()));

        verifyNoInteractions(wallet, biller);
        verify(history).recordStatusChange(any(), eq("Initiated"), eq("Rejected"), anyString());
        verify(idempotency).updateOriginalResponse(eq(10L), eq("INITIATE_PAYMENT"), eq("key-101"), anyString());
    }

    private InitiatePaymentCommand command() {
        return new InitiatePaymentCommand(10L, null, 20L, "APP", "BILLER-1",
                "ELECTRICITY", new BigDecimal("100.00"), "key-101", VerificationLevel.BASIC);
    }
}
