
package com.paylink.payment.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.paylink.payment.application.dto.InitiatePaymentCommand;
import com.paylink.payment.application.dto.PaymentResult;
import com.paylink.payment.application.port.out.*;
import com.paylink.payment.domain.Payment;
import com.paylink.payment.domain.PaymentStatus;
import com.paylink.payment.fraud.*;
import com.paylink.payment.idempotency.IdempotencyRecord;
import com.paylink.payment.retry.RetryPolicy;
import com.paylink.payment.retry.RetrySchedule;
import com.paylink.payment.retry.RetrySchedulePort;
import com.paylink.payment.state.PaymentStateMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class PaymentService {

    private static final String OPERATION = "INITIATE_PAYMENT";
    private static final String IN_PROGRESS = "IN_PROGRESS";
    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    /** Biller calls run on their own threads so the timeout can be enforced here. */
    private static final ExecutorService BILLER_CALLS = Executors.newVirtualThreadPerTaskExecutor();

    private volatile Duration billerTimeout = Duration.ofSeconds(10);

    /** Striped locks that serialise callback/retry handling per payment reference (single instance). */
    private static final Object[] CALLBACK_LOCKS = newLocks(64);

    private static Object[] newLocks(int count) {
        Object[] locks = new Object[count];
        for (int i = 0; i < count; i++) {
            locks[i] = new Object();
        }
        return locks;
    }

    private final WalletPort walletPort;
    private final BillerPaymentPort billerPaymentPort;
    private final FeeQuotePort feeQuotePort;
    private final PaymentRepositoryPort paymentRepository;
    private final IdempotencyPort idempotencyPort;
    private final VelocityPort velocityPort;
    private final DailyPaymentTotalPort dailyPaymentTotalPort;
    private final PaymentEventPublisher eventPublisher;
    private final PaymentStateMachine stateMachine;
    private final PaymentLimitRule paymentLimitRule;
    private final VelocityRule velocityRule;
    private final FraudCheckChain fraudCheckChain;
    private final RetrySchedulePort retrySchedulePort;
    private final RetryPolicy retryPolicy;
    private final PaymentReferenceGenerator referenceGenerator;
    private final ObjectMapper objectMapper;
    private final PaymentStatusHistoryPort historyPort;

    @Autowired
    public PaymentService(
            WalletPort walletPort,
            BillerPaymentPort billerPaymentPort,
            FeeQuotePort feeQuotePort,
            PaymentRepositoryPort paymentRepository,
            IdempotencyPort idempotencyPort,
            VelocityPort velocityPort,
            DailyPaymentTotalPort dailyPaymentTotalPort,
            PaymentEventPublisher eventPublisher,
            PaymentStateMachine stateMachine,
            PaymentLimitRule paymentLimitRule,
            VelocityRule velocityRule,
            RetrySchedulePort retrySchedulePort,
            RetryPolicy retryPolicy,
            PaymentReferenceGenerator referenceGenerator,
            ObjectMapper objectMapper,
            PaymentStatusHistoryPort historyPort
    ) {
        this.walletPort = Objects.requireNonNull(walletPort);
        this.billerPaymentPort = Objects.requireNonNull(billerPaymentPort);
        this.feeQuotePort = Objects.requireNonNull(feeQuotePort);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.idempotencyPort = Objects.requireNonNull(idempotencyPort);
        this.velocityPort = Objects.requireNonNull(velocityPort);
        this.dailyPaymentTotalPort = Objects.requireNonNull(dailyPaymentTotalPort);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.stateMachine = Objects.requireNonNull(stateMachine);
        this.paymentLimitRule = Objects.requireNonNull(paymentLimitRule);
        this.velocityRule = Objects.requireNonNull(velocityRule);
        this.fraudCheckChain = new FraudCheckChain(velocityRule, paymentLimitRule);
        this.retrySchedulePort = Objects.requireNonNull(retrySchedulePort);
        this.retryPolicy = Objects.requireNonNull(retryPolicy);
        this.referenceGenerator = Objects.requireNonNull(referenceGenerator);
        this.objectMapper = Objects.requireNonNull(objectMapper);
        this.historyPort = Objects.requireNonNull(historyPort);
    }

    // Keeps compatibility with tests or existing code using the old constructor.
    public PaymentService(
            WalletPort walletPort,
            BillerPaymentPort billerPaymentPort,
            FeeQuotePort feeQuotePort,
            PaymentRepositoryPort paymentRepository,
            IdempotencyPort idempotencyPort,
            VelocityPort velocityPort,
            DailyPaymentTotalPort dailyPaymentTotalPort,
            PaymentEventPublisher eventPublisher,
            PaymentStateMachine stateMachine,
            PaymentLimitRule paymentLimitRule,
            VelocityRule velocityRule,
            RetrySchedulePort retrySchedulePort,
            RetryPolicy retryPolicy,
            PaymentReferenceGenerator referenceGenerator,
            ObjectMapper objectMapper
    ) {
        this(
                walletPort,
                billerPaymentPort,
                feeQuotePort,
                paymentRepository,
                idempotencyPort,
                velocityPort,
                dailyPaymentTotalPort,
                eventPublisher,
                stateMachine,
                paymentLimitRule,
                velocityRule,
                retrySchedulePort,
                retryPolicy,
                referenceGenerator,
                objectMapper,
                (paymentId, previousStatus, newStatus, reason) -> {
                }
        );
    }

    /** Maximum time to wait for a live biller (configuration: paylink.payment.biller-timeout). */
    @Value("${paylink.payment.biller-timeout:10s}")
    public void setBillerTimeout(Duration billerTimeout) {
        if (billerTimeout == null || billerTimeout.isZero() || billerTimeout.isNegative()) {
            throw new IllegalArgumentException("Biller timeout must be positive");
        }
        this.billerTimeout = billerTimeout;
    }

    public PaymentResult initiatePayment(InitiatePaymentCommand command) {

        Objects.requireNonNull(command, "Payment command is required");

        // 1. Check idempotency
        String fingerprint = generateFingerprint(command);

        Optional<IdempotencyRecord> existingRecord =
                idempotencyPort.findByKey(
                        command.customerId(),
                        OPERATION,
                        command.idempotencyKey()
                );

        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();

            if (!record.customerId().equals(command.customerId())
                    || !record.operation().equals(OPERATION)) {
                throw new IllegalStateException(
                        "Idempotency key is already used by another request"
                );
            }

            if (!record.requestFingerprint().equals(fingerprint)) {
                throw new IllegalStateException(
                        "Idempotency key was reused with different payment data"
                );
            }

            if (IN_PROGRESS.equals(record.originalResponse())) {
                Payment inProgress = paymentRepository.findByReference(record.paymentReference())
                        .orElseThrow(() -> new IllegalStateException(
                                "Idempotency reservation has no payment record"));
                return createResult(inProgress, "Payment is already being processed");
            }
            return deserializeResult(record.originalResponse());
        }

        // 2. Run the fraud chain (velocity / blocked account, then payment limits).
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        LocalDateTime blockedUntil =
                velocityPort.findBlockedUntil(command.customerId());

        int recentPayments = velocityPort.countPaymentsSince(
                command.customerId(),
                now.minusSeconds(velocityRule.getWindowSeconds())
        );

        LocalDateTime cairoDayStartUtc = LocalDate.now(ZoneId.of("Africa/Cairo"))
                .atStartOfDay(ZoneId.of("Africa/Cairo"))
                .withZoneSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
        BigDecimal dailyTotal = dailyPaymentTotalPort.getTotalPaymentsSince(
                command.customerId(), cairoDayStartUtc);

        com.paylink.payment.fraud.VerificationLevel persistedVerificationLevel =
                dailyPaymentTotalPort.getVerificationLevel(
                        command.customerId(), command.verificationLevel());
        // A null result is only possible from a lightweight test adapter; the production
        // persistence adapter always returns the account's stored verification level.
        if (persistedVerificationLevel == null) {
            persistedVerificationLevel = command.verificationLevel();
        }

        FraudVerdict fraudVerdict = fraudCheckChain.evaluate(new FraudContext(
                command.customerId(),
                persistedVerificationLevel,
                command.amount(),
                dailyTotal,
                recentPayments,
                now,
                blockedUntil
        ));

        if (fraudVerdict.isBlocked() && fraudVerdict.blockedUntil() != null) {
            velocityPort.blockCustomer(
                    command.customerId(),
                    fraudVerdict.blockedUntil()
            );
        }

        // 3. Calculate payment fee (needed for the payment record in every case)
        FeeQuote feeQuote = feeQuotePort.quote(
                command.serviceCode(),
                command.amount(),
                command.billerCode(),
                Instant.now()
        );

        // 5. Create payment
        String paymentReference = referenceGenerator.generate();

        Payment payment = new Payment(
                command.customerId(),
                command.agentId(),
                command.serviceId(),
                command.channel(),
                command.amount(),
                feeQuote.fee(),
                feeQuote.totalAmount(),
                paymentReference
        );

        payment = paymentRepository.save(payment);

        // Claim the scoped idempotency key before any wallet/biller side effect.
        // The database unique index is the cross-instance arbiter.
        try {
            idempotencyPort.save(new IdempotencyRecord(
                    command.idempotencyKey(), command.customerId(), OPERATION,
                    fingerprint, paymentReference, IN_PROGRESS, LocalDateTime.now()));
        } catch (org.springframework.dao.DataIntegrityViolationException duplicateKey) {
            paymentRepository.deleteByReference(paymentReference);
            IdempotencyRecord winner = idempotencyPort.findByKey(
                    command.customerId(), OPERATION, command.idempotencyKey())
                    .orElseThrow(() -> duplicateKey);
            if (!winner.requestFingerprint().equals(fingerprint)) {
                throw new IllegalStateException(
                        "Idempotency key was reused with different payment data");
            }
            if (IN_PROGRESS.equals(winner.originalResponse())) {
                Payment existing = paymentRepository.findByReference(winner.paymentReference())
                        .orElseThrow(() -> new IllegalStateException("Payment reservation is incomplete"));
                return createResult(existing, "Payment is already being processed");
            }
            return deserializeResult(winner.originalResponse());
        }

        // Fraud failure: Initiated -> Rejected, recorded and stored for idempotent replay.
        if (fraudVerdict.isBlocked()) {
            return rejectByFraud(command, fingerprint, payment, fraudVerdict);
        }

        publishPaymentCreatedSafely(payment);

        // 6. Hold wallet funds before contacting the biller
        WalletHoldResult holdResult;
        try {
            holdResult = command.agentId() == null
                    ? walletPort.holdFunds(command.customerId(), payment.getTotalAmount(), paymentReference)
                    : walletPort.holdFunds(command.customerId(), command.agentId(),
                            payment.getTotalAmount(), paymentReference);
        } catch (RuntimeException exception) {
            log.error("Wallet hold failed for payment {}", paymentReference, exception);
            holdResult = new WalletHoldResult(false, null, "Wallet service unavailable");
        }

        if (holdResult == null || !holdResult.accepted()) {

            String reason = holdResult == null
                    ? "No response from wallet"
                    : holdResult.reason();

            changeStatus(
                    payment,
                    PaymentStatus.Rejected,
                    "Wallet rejected the funds hold: " + reason
            );

            PaymentResult result = createResult(
                    payment,
                    "Wallet rejected the funds hold: " + reason
            );

            saveIdempotency(command, fingerprint, paymentReference, result);

            return result;
        }

        // Persist the hold token: callbacks and retries must act on the same hold.
        payment.setHoldReference(holdResult.holdReference());
        payment = paymentRepository.save(payment);

        // 7. Funds held successfully
        changeStatus(payment, PaymentStatus.FundsHeld, "Wallet funds held");

        // 8. Send payment to the biller
        changeStatus(payment, PaymentStatus.SentToBiller, "Payment sent to biller");

        BillerPaymentResult billerResult;

        try {
            BillerPaymentCommand billerCommand = new BillerPaymentCommand(
                    paymentReference,
                    command.billerCode(),
                    command.serviceCode(),
                    command.amount()
            );
            billerResult = callBiller(() -> billerPaymentPort.submit(billerCommand), paymentReference);

            if (billerResult == null || billerResult.outcome() == null) {
                billerResult = new BillerPaymentResult(
                        BillerOutcome.UNKNOWN,
                        null,
                        "EMPTY_RESPONSE",
                        "Biller returned an empty or invalid response"
                );
            }

        } catch (RuntimeException exception) {

            billerResult = new BillerPaymentResult(
                    BillerOutcome.UNKNOWN,
                    null,
                    "BILLER_ERROR",
                    "Biller response could not be confirmed"
            );
        }

        // Store the biller's reference for later inquiry/callback correlation.
        if (billerResult.billerReference() != null
                && !billerResult.billerReference().isBlank()) {
            payment.setBillerReference(billerResult.billerReference());
            payment = paymentRepository.save(payment);
        }

        // 9. Handle biller response
        PaymentResult result;

        switch (billerResult.outcome()) {

            case SUCCESS -> {
                try {
                    walletPort.confirmHold(holdResult.holdReference());

                    changeStatus(
                            payment,
                            PaymentStatus.Completed,
                            "Biller confirmed payment and wallet hold was confirmed"
                    );

                    result = createResult(
                            payment,
                            "Payment completed successfully"
                    );

                } catch (RuntimeException exception) {

                    changeStatus(
                            payment,
                            PaymentStatus.Unknown,
                            "Biller succeeded but wallet confirmation failed"
                    );

                    scheduleRetry(paymentReference);

                    result = createResult(
                            payment,
                            "Payment result is unknown. It will be checked again."
                    );
                }
            }

            case FAILED -> {

                try {
                    walletPort.releaseHold(holdResult.holdReference());

                    changeStatus(
                            payment,
                            PaymentStatus.Failed,
                            failureReason(billerResult)
                    );

                    changeStatus(
                            payment,
                            PaymentStatus.Refunded,
                            "Wallet hold released"
                    );

                    result = createResult(
                            payment,
                            "Biller rejected the payment: "
                                    + billerResult.reasonMessage()
                    );

                } catch (RuntimeException exception) {

                    changeStatus(
                            payment,
                            PaymentStatus.Unknown,
                            "Biller rejected payment but wallet hold release failed"
                    );

                    scheduleRetry(paymentReference);

                    result = createResult(
                            payment,
                            "Biller rejected the payment, but the wallet release needs reconciliation."
                    );
                }
            }

            case PENDING, UNKNOWN -> {

                log.warn("Payment {} is Unknown (biller outcome {}, reason {}); funds stay held",
                        paymentReference, billerResult.outcome(), billerResult.reasonCode());
                changeStatus(
                        payment,
                        PaymentStatus.Unknown,
                        "Biller payment outcome is not confirmed"
                );

                // Keep the funds held until reconciliation.
                scheduleRetry(paymentReference);

                result = createResult(
                        payment,
                        "Payment result is unknown. It will be checked again."
                );
            }

            default -> throw new IllegalStateException(
                    "Unsupported biller outcome"
            );
        }

        // 10. Save the original response for duplicate requests
        saveIdempotency(command, fingerprint, paymentReference, result);

        return result;
    }

    private PaymentResult rejectByFraud(InitiatePaymentCommand command, String fingerprint,
                                        Payment payment, FraudVerdict verdict) {
        String reason = "Fraud check failed (" + verdict.ruleName() + "): " + verdict.reason();
        log.warn("Payment {} rejected: {}", payment.getReference(), reason);

        changeStatus(payment, PaymentStatus.Rejected, reason);
        saveIdempotency(command, fingerprint, payment.getReference(),
                createResult(payment, reason));

        if (FraudVerdict.VELOCITY.equals(verdict.ruleName())) {
            throw new IllegalStateException(
                    "Payment blocked by velocity rule: " + verdict.reason());
        }
        throw new IllegalArgumentException("Payment rejected: " + verdict.reason());
    }

    /**
     * Calls the biller with the configured timeout. Any timeout, interruption or
     * failure returns UNKNOWN: the biller may still have processed the payment,
     * so the money must stay held.
     */
    private BillerPaymentResult callBiller(Callable<BillerPaymentResult> call, String reference) {
        Future<BillerPaymentResult> future = BILLER_CALLS.submit(call);
        try {
            return future.get(billerTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException exception) {
            future.cancel(true);
            log.warn("Biller call for {} timed out after {}", reference, billerTimeout);
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, null, "BILLER_TIMEOUT",
                    "Biller did not answer within " + billerTimeout.toSeconds() + " seconds");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, null, "BILLER_INTERRUPTED",
                    "Biller call was interrupted");
        } catch (ExecutionException exception) {
            log.warn("Biller call for {} failed: {}", reference, String.valueOf(exception.getCause()));
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, null, "BILLER_ERROR",
                    "Biller response could not be confirmed");
        }
    }

    private String failureReason(BillerPaymentResult result) {
        String code = result.reasonCode() == null ? "" : result.reasonCode().trim();
        String message = result.reasonMessage() == null ? "" : result.reasonMessage().trim();
        if (code.isBlank() && message.isBlank()) return "Biller rejected the payment";
        if (code.isBlank()) return message;
        if (message.isBlank()) return code;
        return code + ": " + message;
    }

    private void changeStatus(
            Payment payment,
            PaymentStatus newStatus,
            String reason
    ) {
        String previousStatus = payment.getStatus().name();

        stateMachine.transition(payment, newStatus);

        Payment savedPayment = paymentRepository.save(payment);

        try {
            historyPort.recordStatusChange(
                    savedPayment.getPaymentId(),
                    previousStatus,
                    newStatus.name(),
                    reason
            );
        } catch (RuntimeException ignored) {
            // History failure must not undo the payment status.
        }

        try {
            eventPublisher.publishPaymentStatusChanged(
                    savedPayment,
                    previousStatus,
                    reason
            );
        } catch (RuntimeException ignored) {
            // Event publishing failure must not undo the payment status.
        }
    }

    private void publishPaymentCreatedSafely(Payment payment) {
        try {
            eventPublisher.publishPaymentCreated(payment);
        } catch (RuntimeException ignored) {
            // Event publishing failure must not stop payment processing.
        }
    }

    private void scheduleRetry(String paymentReference) {

        int attemptNumber = 1;

        if (retryPolicy.canRetry(0)) {

            LocalDateTime nextRetryAt = LocalDateTime.now()
                    .plus(retryPolicy.getDelayForAttempt(attemptNumber));

            retrySchedulePort.schedule(
                    new RetrySchedule(
                            paymentReference,
                            attemptNumber,
                            nextRetryAt
                    )
            );
        }
    }

    private void saveIdempotency(
            InitiatePaymentCommand command,
            String fingerprint,
            String paymentReference,
            PaymentResult result
    ) {
        try {
            String response = objectMapper.writeValueAsString(result);

            idempotencyPort.updateOriginalResponse(
                    command.customerId(), OPERATION, command.idempotencyKey(), response);

        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Could not save the original payment response",
                    exception
            );
        }
    }

    private PaymentResult deserializeResult(String response) {
        try {
            return objectMapper.readValue(
                    response,
                    PaymentResult.class
            );

        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Could not retrieve the original payment response",
                    exception
            );
        }
    }

    private PaymentResult createResult(
            Payment payment,
            String message
    ) {
        return new PaymentResult(
                payment.getPaymentId(),
                payment.getReference(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getFee(),
                payment.getTotalAmount(),
                message
        );
    }

    private String generateFingerprint(
            InitiatePaymentCommand command
    ) {
        String requestData = String.join("|",
                command.customerId().toString(),
                String.valueOf(command.agentId()),
                command.serviceId().toString(),
                command.channel(),
                command.billerCode(),
                command.serviceCode(),
                command.amount().toPlainString()
        );

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(
                            requestData.getBytes(StandardCharsets.UTF_8)
                    )
            );

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Could not generate payment fingerprint",
                    exception
            );
        }
    }

    /** Returns a payment by its stable PayLink reference. */
    public PaymentResult findPayment(String reference) {
        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        return createResult(payment, "Payment status retrieved");
    }

    /** Returns the persisted state-change history for a payment reference. */
    public java.util.List<PaymentStatusHistoryPort.PaymentStatusHistoryEntry> findPaymentHistory(String reference) {
        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (payment.getPaymentId() == null) {
            throw new IllegalStateException("Payment has not been persisted");
        }
        return historyPort.findByPaymentId(payment.getPaymentId());
    }

    /**
     * Processes a biller callback idempotently at the state level.
     * Duplicate/late callbacks cannot move a final payment to another state.
     */
    public PaymentResult handleBillerCallback(String paymentReference,
                                               BillerPaymentResult callback) {
        Objects.requireNonNull(callback, "Callback result is required");
        Objects.requireNonNull(paymentReference, "Payment reference is required");
        // Two callbacks (or a callback and a retry) for the same payment must not run at
        // the same time: the second one then sees the final state and is ignored.
        Object lock = CALLBACK_LOCKS[Math.floorMod(paymentReference.hashCode(), CALLBACK_LOCKS.length)];
        synchronized (lock) {
            return applyBillerOutcome(paymentReference, callback);
        }
    }

    private PaymentResult applyBillerOutcome(String paymentReference,
                                             BillerPaymentResult callback) {
        Payment payment = paymentRepository.findByReference(paymentReference)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));

        if (payment.getStatus() == PaymentStatus.Completed
                || payment.getStatus() == PaymentStatus.Rejected
                || payment.getStatus() == PaymentStatus.Refunded) {
            log.info("Duplicate biller callback ignored for payment {} (status {}, outcome {})",
                    paymentReference, payment.getStatus(), callback.outcome());
            return createResult(payment, "Duplicate callback ignored");
        }
        if (payment.getStatus() != PaymentStatus.Unknown
                && payment.getStatus() != PaymentStatus.SentToBiller) {
            throw new IllegalStateException("Callback is not valid for payment state "
                    + payment.getStatus());
        }

        if (callback.outcome() == BillerOutcome.SUCCESS) {
            walletPort.confirmHold(payment.getHoldReference());
            changeStatus(payment, PaymentStatus.Completed, "Biller callback confirmed payment");
            retrySchedulePort.remove(paymentReference);
            return createResult(payment, "Payment completed successfully");
        }
        if (callback.outcome() == BillerOutcome.FAILED) {
            // Only release funds after the biller has definitively confirmed failure.
            walletPort.releaseHold(payment.getHoldReference());
            changeStatus(payment, PaymentStatus.Failed, failureReason(callback));
            changeStatus(payment, PaymentStatus.Refunded, "Wallet hold released");
            retrySchedulePort.remove(paymentReference);
            return createResult(payment, "Payment failed; funds released");
        }
        return createResult(payment, "Payment remains unknown; funds stay held");
    }

    /** Executes one persisted Unknown-payment inquiry attempt. */
    public void processRetry(RetrySchedule schedule) {
        Payment payment = paymentRepository.findByReference(schedule.paymentReference())
                .orElse(null);
        if (payment == null || payment.getStatus() != PaymentStatus.Unknown) {
            retrySchedulePort.removeAttempt(schedule.paymentReference(), schedule.attemptNumber());
            return;
        }

        BillerPaymentResult inquiry;
        try {
            if (payment.getBillerReference() == null || payment.getBillerReference().isBlank()) {
                // Never submit again when the original biller reference is unknown:
                // that could charge the customer twice. Reconciliation must resolve it.
                inquiry = new BillerPaymentResult(BillerOutcome.UNKNOWN, null,
                        "MISSING_BILLER_REFERENCE", "Awaiting reconciliation");
            } else {
                final String billerReference = payment.getBillerReference();
                inquiry = callBiller(() -> billerPaymentPort.inquire(billerReference),
                        schedule.paymentReference());
            }
            if (inquiry == null || inquiry.outcome() == null) {
                inquiry = new BillerPaymentResult(BillerOutcome.UNKNOWN, null,
                        "EMPTY_INQUIRY", "Biller inquiry returned no outcome");
            }
        } catch (RuntimeException ex) {
            inquiry = new BillerPaymentResult(BillerOutcome.UNKNOWN, null,
                    "INQUIRY_ERROR", "Biller outcome could not be confirmed");
        }

        retrySchedulePort.removeAttempt(schedule.paymentReference(), schedule.attemptNumber());

        if (inquiry.outcome() == BillerOutcome.SUCCESS
                || inquiry.outcome() == BillerOutcome.FAILED) {
            handleBillerCallback(schedule.paymentReference(), inquiry);
            return;
        }

        if (retryPolicy.canRetry(schedule.attemptNumber())) {
            int nextAttempt = schedule.attemptNumber() + 1;
            retrySchedulePort.schedule(new RetrySchedule(
                    schedule.paymentReference(),
                    nextAttempt,
                    LocalDateTime.now().plus(retryPolicy.getDelayForAttempt(nextAttempt))));
        }
        // After attempt 3 the payment deliberately remains Unknown for reconciliation.
    }
}
