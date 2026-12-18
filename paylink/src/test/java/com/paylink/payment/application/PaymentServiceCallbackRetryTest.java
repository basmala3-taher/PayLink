package com.paylink.payment.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paylink.payment.application.port.out.*;
import com.paylink.payment.application.dto.PaymentResult;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.fraud.PaymentLimitRule;
import com.paylink.payment.fraud.VelocityRule;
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

class PaymentServiceCallbackRetryTest {
    private WalletPort wallet;
    private BillerPaymentPort biller;
    private PaymentRepositoryPort payments;
    private RetrySchedulePort retries;
    private PaymentStatusHistoryPort history;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        wallet = mock(WalletPort.class);
        biller = mock(BillerPaymentPort.class);
        FeeQuotePort fees = mock(FeeQuotePort.class);
        payments = mock(PaymentRepositoryPort.class);
        IdempotencyPort idempotency = mock(IdempotencyPort.class);
        VelocityPort velocity = mock(VelocityPort.class);
        DailyPaymentTotalPort daily = mock(DailyPaymentTotalPort.class);
        PaymentEventPublisher events = mock(PaymentEventPublisher.class);
        retries = mock(RetrySchedulePort.class);
        history = mock(PaymentStatusHistoryPort.class);

        service = new PaymentService(wallet, biller, fees, payments, idempotency,
                velocity, daily, events, new PaymentStateMachine(),
                new PaymentLimitRule(), new VelocityRule(), retries,
                new RetryPolicy(), new PaymentReferenceGenerator(),
                new ObjectMapper(), history);
    }

    @Test
    void successfulCallbackConfirmsHoldAndRemovesRetry() {
        Payment payment = unknownPayment("BILLER-REF-1");
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));

        PaymentResult result = service.handleBillerCallback("PAY-CALLBACK",
                billerResult(BillerOutcome.SUCCESS));

        assertEquals(PaymentStatus.Completed, result.status());
        verify(wallet).confirmHold("HOLD-CALLBACK");
        verify(wallet, never()).releaseHold(anyString());
        verify(retries).remove("PAY-CALLBACK");
    }

    @Test
    void failedCallbackReleasesHoldAndRefundsPayment() {
        Payment payment = unknownPayment("BILLER-REF-2");
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));

        PaymentResult result = service.handleBillerCallback("PAY-CALLBACK",
                billerResult(BillerOutcome.FAILED));

        assertEquals(PaymentStatus.Refunded, result.status());
        verify(wallet).releaseHold("HOLD-CALLBACK");
        verify(wallet, never()).confirmHold(anyString());
        verify(retries).remove("PAY-CALLBACK");
    }

    @Test
    void duplicateCallbackAfterCompletionHasNoWalletSideEffects() {
        Payment payment = unknownPayment("BILLER-REF-3");
        payment.updateStatus(PaymentStatus.Completed);
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));

        PaymentResult result = service.handleBillerCallback("PAY-CALLBACK",
                billerResult(BillerOutcome.FAILED));

        assertEquals(PaymentStatus.Completed, result.status());
        assertEquals("Duplicate callback ignored", result.message());
        verifyNoInteractions(wallet, retries);
    }

    @Test
    void pendingCallbackLeavesPaymentUnknownAndKeepsRetry() {
        Payment payment = unknownPayment("BILLER-REF-4");
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));

        PaymentResult result = service.handleBillerCallback("PAY-CALLBACK",
                billerResult(BillerOutcome.PENDING));

        assertEquals(PaymentStatus.Unknown, result.status());
        verifyNoInteractions(wallet, retries);
    }

    @Test
    void retrySuccessInquiryCompletesPaymentThroughCallback() {
        Payment payment = unknownPayment("BILLER-REF-5");
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));
        when(biller.inquire("BILLER-REF-5")).thenReturn(billerResult(BillerOutcome.SUCCESS));

        service.processRetry(schedule("PAY-RETRY", 1));

        assertEquals(PaymentStatus.Completed, payment.getStatus());
        verify(wallet).confirmHold("HOLD-CALLBACK");
        verify(retries).removeAttempt("PAY-RETRY", 1);
        verify(retries).remove("PAY-RETRY");
        verify(retries, never()).schedule(any(RetrySchedule.class));
    }

    @Test
    void retryFailedInquiryReleasesHoldAndRefundsPayment() {
        Payment payment = unknownPayment("BILLER-REF-6");
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));
        when(biller.inquire("BILLER-REF-6")).thenReturn(billerResult(BillerOutcome.FAILED));

        service.processRetry(schedule("PAY-RETRY", 1));

        assertEquals(PaymentStatus.Refunded, payment.getStatus());
        verify(wallet).releaseHold("HOLD-CALLBACK");
        verify(retries).removeAttempt("PAY-RETRY", 1);
        verify(retries).remove("PAY-RETRY");
    }

    @Test
    void retryUnknownInquirySchedulesNextAttempt() {
        Payment payment = unknownPayment("BILLER-REF-7");
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));
        when(biller.inquire("BILLER-REF-7")).thenReturn(billerResult(BillerOutcome.UNKNOWN));

        service.processRetry(schedule("PAY-RETRY", 1));

        assertEquals(PaymentStatus.Unknown, payment.getStatus());
        verify(retries).removeAttempt("PAY-RETRY", 1);
        verify(retries).schedule(argThat(next ->
                next.paymentReference().equals("PAY-RETRY")
                        && next.attemptNumber() == 2));
        verifyNoInteractions(wallet);
    }

    @Test
    void retryDoesNotResubmitWhenBillerReferenceIsMissing() {
        Payment payment = unknownPayment(null);
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));

        service.processRetry(schedule("PAY-RETRY", 2));

        verify(biller, never()).submit(any(BillerPaymentCommand.class));
        verify(biller, never()).inquire(anyString());
        verify(retries).removeAttempt("PAY-RETRY", 2);
        verify(retries).schedule(argThat(next -> next.attemptNumber() == 3));
    }

    @Test
    void retryStopsSchedulingAfterThirdAttempt() {
        Payment payment = unknownPayment("BILLER-REF-8");
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));
        when(biller.inquire("BILLER-REF-8")).thenReturn(billerResult(BillerOutcome.UNKNOWN));

        service.processRetry(schedule("PAY-RETRY", 3));

        verify(retries).removeAttempt("PAY-RETRY", 3);
        verify(retries, never()).schedule(any(RetrySchedule.class));
        assertEquals(PaymentStatus.Unknown, payment.getStatus());
    }

    @Test
    void retryRemovesStaleScheduleWhenPaymentIsMissingOrNoLongerUnknown() {
        Payment completed = unknownPayment("BILLER-REF-9");
        completed.updateStatus(PaymentStatus.Completed);
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(completed));

        service.processRetry(schedule("PAY-RETRY", 1));

        verify(retries).removeAttempt("PAY-RETRY", 1);
        verifyNoInteractions(biller, wallet);
    }

    @Test
    void callbackForUnknownPaymentThrows() {
        when(payments.findByReference("MISSING")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.handleBillerCallback("MISSING", billerResult(BillerOutcome.SUCCESS)));
    }


    @Test
    void duplicateFailureCallbackAfterRefundDoesNotReleaseFundsAgain() {
        Payment payment = unknownPayment("BILLER-REF-10");
        payment.updateStatus(PaymentStatus.Refunded);
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));

        PaymentResult result = service.handleBillerCallback("PAY-CALLBACK",
                billerResult(BillerOutcome.FAILED));

        assertEquals(PaymentStatus.Refunded, result.status());
        assertEquals("Duplicate callback ignored", result.message());
        verifyNoInteractions(wallet, retries);
    }

    @Test
    void retrySchedulesNextAttemptWhenBillerInquiryThrows() {
        Payment payment = unknownPayment("BILLER-REF-11");
        when(payments.findByReference("PAY-RETRY")).thenReturn(Optional.of(payment));
        when(biller.inquire("BILLER-REF-11")).thenThrow(new IllegalStateException("biller offline"));

        service.processRetry(schedule("PAY-RETRY", 1));

        assertEquals(PaymentStatus.Unknown, payment.getStatus());
        verify(retries).removeAttempt("PAY-RETRY", 1);
        verify(retries).schedule(argThat(next -> next.attemptNumber() == 2));
        verifyNoInteractions(wallet);
    }

    @Test
    void retryRemovesScheduleWhenPaymentDoesNotExist() {
        when(payments.findByReference("PAY-MISSING")).thenReturn(Optional.empty());

        service.processRetry(schedule("PAY-MISSING", 1));

        verify(retries).removeAttempt("PAY-MISSING", 1);
        verifyNoInteractions(biller, wallet);
    }

    @Test
    void twoSimultaneousSuccessCallbacksCompleteThePaymentOnlyOnce() throws Exception {
        Payment payment = unknownPayment("BILLER-REF-CONCURRENT");
        when(payments.findByReference("PAY-CALLBACK")).thenReturn(Optional.of(payment));
        when(payments.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.CountDownLatch start = new java.util.concurrent.CountDownLatch(1);
        java.util.List<java.util.concurrent.Future<PaymentResult>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 2; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                return service.handleBillerCallback("PAY-CALLBACK", billerResult(BillerOutcome.SUCCESS));
            }));
        }
        start.countDown();
        for (java.util.concurrent.Future<PaymentResult> future : futures) {
            assertEquals(PaymentStatus.Completed, future.get().status());
        }
        pool.shutdown();

        verify(wallet, times(1)).confirmHold("HOLD-CALLBACK");
    }

    private Payment unknownPayment(String billerReference) {
        Payment payment = new Payment(10L, null, 20L, "APP",
                new BigDecimal("100.00"), new BigDecimal("2.50"),
                new BigDecimal("102.50"), "PAY-CALLBACK");
        payment.assignPaymentId(501L);
        payment.setHoldReference("HOLD-CALLBACK");
        payment.setBillerReference(billerReference);
        payment.updateStatus(PaymentStatus.Unknown);
        return payment;
    }

    private BillerPaymentResult billerResult(BillerOutcome outcome) {
        return new BillerPaymentResult(outcome, "BILLER-REF", null, null);
    }

    private RetrySchedule schedule(String reference, int attempt) {
        return new RetrySchedule(reference, attempt, LocalDateTime.now());
    }
}
