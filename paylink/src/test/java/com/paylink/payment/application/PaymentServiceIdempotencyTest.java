package com.paylink.payment.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.paylink.payment.application.dto.InitiatePaymentCommand;
import com.paylink.payment.application.dto.PaymentResult;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.application.port.out.*;
import com.paylink.payment.fraud.PaymentLimitRule;
import com.paylink.payment.fraud.VerificationLevel;
import com.paylink.payment.fraud.VelocityRule;
import com.paylink.payment.idempotency.IdempotencyRecord;
import com.paylink.payment.retry.RetryPolicy;
import com.paylink.payment.retry.RetrySchedulePort;
import com.paylink.payment.state.PaymentStateMachine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import java.util.List;

class PaymentServiceIdempotencyTest {

    private IdempotencyPort idempotencyPort;
    private PaymentService paymentService;
    private PaymentRepositoryPort paymentRepository;
    private WalletPort walletPort;
    private BillerPaymentPort billerPaymentPort;
    private FeeQuotePort feeQuotePort;
    private VelocityPort velocityPort;
    private DailyPaymentTotalPort dailyPaymentTotalPort;
    private PaymentEventPublisher eventPublisher;
    private RetrySchedulePort retrySchedulePort;
    private PaymentStatusHistoryPort historyPort;

    @BeforeEach
    void setUp() {
        walletPort = mock(WalletPort.class);
        billerPaymentPort = mock(BillerPaymentPort.class);
        feeQuotePort = mock(FeeQuotePort.class);
        paymentRepository = mock(PaymentRepositoryPort.class);
        idempotencyPort = mock(IdempotencyPort.class);
        velocityPort = mock(VelocityPort.class);
        dailyPaymentTotalPort = mock(DailyPaymentTotalPort.class);
        eventPublisher = mock(PaymentEventPublisher.class);
        retrySchedulePort = mock(RetrySchedulePort.class);
        historyPort = mock(PaymentStatusHistoryPort.class);

        paymentService = new PaymentService(
                walletPort,
                billerPaymentPort,
                feeQuotePort,
                paymentRepository,
                idempotencyPort,
                velocityPort,
                dailyPaymentTotalPort,
                eventPublisher,
                new PaymentStateMachine(),
                new PaymentLimitRule(),
                new VelocityRule(),
                retrySchedulePort,
                new RetryPolicy(),
                new PaymentReferenceGenerator(),
                new ObjectMapper(),
                historyPort
        );
    }

    @Test
    void rejectsReusingSameKeyWithDifferentPaymentData() {
        InitiatePaymentCommand original = command(new BigDecimal("100.00"));
        IdempotencyRecord existing = new IdempotencyRecord(
                "same-key", 10L, "INITIATE_PAYMENT", "original-request-fingerprint",
                "PAY-EXISTING", "IN_PROGRESS", LocalDateTime.now()
        );

        when(idempotencyPort.findByKey(10L, "INITIATE_PAYMENT", "same-key"))
                .thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class,
                () -> paymentService.initiatePayment(command(new BigDecimal("150.00"))));
    }


    @Test
    void returnsStoredResultForSameKeyAndSameRequestWithoutRepeatingSideEffects() throws Exception {
        InitiatePaymentCommand command = command(new BigDecimal("100.00"));
        PaymentResult originalResult = new PaymentResult(41L, "PAY-ORIGINAL",
                PaymentStatus.Completed, new BigDecimal("100.00"),
                new BigDecimal("2.50"), new BigDecimal("102.50"),
                "Payment completed successfully");
        String fingerprint = fingerprint(command);
        IdempotencyRecord existing = new IdempotencyRecord(
                "same-key", 10L, "INITIATE_PAYMENT", fingerprint,
                "PAY-ORIGINAL", new ObjectMapper().writeValueAsString(originalResult),
                LocalDateTime.now());

        when(idempotencyPort.findByKey(10L, "INITIATE_PAYMENT", "same-key"))
                .thenReturn(Optional.of(existing));

        PaymentResult actual = paymentService.initiatePayment(command);

        assertEquals(originalResult, actual);
        verifyNoInteractions(walletPort, billerPaymentPort, feeQuotePort,
                paymentRepository, velocityPort, dailyPaymentTotalPort,
                eventPublisher, retrySchedulePort, historyPort);
    }

    @Test
    void retrievesPaymentStatusHistoryByPaymentReference() {
        Payment payment = new Payment(10L, null, 20L, "APP",
                new BigDecimal("100.00"), new BigDecimal("2.50"),
                new BigDecimal("102.50"), "PAY-HISTORY");
        payment.assignPaymentId(41L);
        when(paymentRepository.findByReference("PAY-HISTORY"))
                .thenReturn(Optional.of(payment));
        when(historyPort.findByPaymentId(41L)).thenReturn(List.of());

        assertEquals(List.of(), paymentService.findPaymentHistory("PAY-HISTORY"));
        verify(historyPort, times(1)).findByPaymentId(41L);
    }


    @Test
    void returnsExistingPaymentWhenSameIdempotencyKeyIsStillInProgress() {
        InitiatePaymentCommand command = command(new BigDecimal("100.00"));
        IdempotencyRecord existing = new IdempotencyRecord(
                "same-key", 10L, "INITIATE_PAYMENT", fingerprintUnchecked(command),
                "PAY-IN-PROGRESS", "IN_PROGRESS", LocalDateTime.now());
        Payment inProgress = new Payment(10L, null, 20L, "APP",
                new BigDecimal("100.00"), new BigDecimal("2.50"),
                new BigDecimal("102.50"), "PAY-IN-PROGRESS");
        inProgress.assignPaymentId(42L);

        when(idempotencyPort.findByKey(10L, "INITIATE_PAYMENT", "same-key"))
                .thenReturn(Optional.of(existing));
        when(paymentRepository.findByReference("PAY-IN-PROGRESS"))
                .thenReturn(Optional.of(inProgress));

        PaymentResult result = paymentService.initiatePayment(command);

        assertEquals(PaymentStatus.Initiated, result.status());
        assertEquals("PAY-IN-PROGRESS", result.paymentReference());
        assertEquals("Payment is already being processed", result.message());
        verifyNoInteractions(walletPort, billerPaymentPort, feeQuotePort,
                velocityPort, dailyPaymentTotalPort, eventPublisher,
                retrySchedulePort, historyPort);
    }

    private String fingerprintUnchecked(InitiatePaymentCommand command) {
        try {
            return fingerprint(command);
        } catch (Exception exception) {
            throw new AssertionError(exception);
        }
    }

    private String fingerprint(InitiatePaymentCommand command) throws Exception {
        String requestData = String.join("|", command.customerId().toString(),
                String.valueOf(command.agentId()), command.serviceId().toString(),
                command.channel(), command.billerCode(), command.serviceCode(),
                command.amount().toPlainString(), command.verificationLevel().name());
        return java.util.HexFormat.of().formatHex(
                java.security.MessageDigest.getInstance("SHA-256")
                        .digest(requestData.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private InitiatePaymentCommand command(BigDecimal amount) {
        return new InitiatePaymentCommand(
                10L, null, 20L, "APP", "BILLER-1", "ELECTRICITY",
                amount, "same-key", VerificationLevel.BASIC
        );
    }
}
