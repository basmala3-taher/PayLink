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
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hard cases from section 2.7 of the Student Brief that need real timing or real
 * concurrency (timeout, duplicate request, two payments for one balance).
 * Hand-written in-memory fakes are used instead of mocks so that several threads
 * can use them safely. The fakes enforce the same uniqueness rule as the SQL
 * unique index, so these tests prove the service logic, not SQL Server itself.
 */
class PaymentServiceHardCasesTest {

    private FakeWallet wallet;
    private FakeBiller biller;
    private InMemoryPayments payments;
    private InMemoryIdempotency idempotency;
    private RecordingHistory history;
    private RecordingRetries retries;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        biller = new FakeBiller();
        payments = new InMemoryPayments();
        idempotency = new InMemoryIdempotency();
        history = new RecordingHistory();
        retries = new RecordingRetries();
        buildService(new FakeWallet(new BigDecimal("10000.00")));
    }

    private void buildService(FakeWallet newWallet) {
        wallet = newWallet;
        FeeQuotePort fees = (serviceCode, amount, billerCode, at) ->
                new FeeQuote(new BigDecimal("2.50"), amount.add(new BigDecimal("2.50")), "EGP");
        VelocityPort velocity = new VelocityPort() {
            public int countPaymentsSince(Long customerId, LocalDateTime since) { return 0; }
            public LocalDateTime findBlockedUntil(Long customerId) { return null; }
            public void blockCustomer(Long customerId, LocalDateTime blockedUntil) { }
        };
        DailyPaymentTotalPort daily = (customerId, start) -> BigDecimal.ZERO;
        PaymentEventPublisher events = new PaymentEventPublisher() {
            public void publishPaymentCreated(Payment payment) { }
            public void publishPaymentStatusChanged(Payment payment, String previousStatus) { }
        };
        service = new PaymentService(wallet, biller, fees, payments, idempotency, velocity, daily,
                events, new PaymentStateMachine(), new PaymentLimitRule(), new VelocityRule(),
                retries, new RetryPolicy(), new PaymentReferenceGenerator(), new ObjectMapper(), history);
    }

    // Hard case 2: the biller answers after the timeout -> Unknown, money stays held.
    @Test
    void billerThatAnswersAfterTheTimeoutLeavesPaymentUnknownAndFundsHeld() {
        service.setBillerTimeout(Duration.ofMillis(200));
        biller.delayMillis = 3000;
        biller.outcome = BillerOutcome.SUCCESS;

        long start = System.nanoTime();
        PaymentResult result = service.initiatePayment(command("key-timeout", "100.00"));
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(PaymentStatus.Unknown, result.status());
        assertTrue(elapsedMillis < 2500, "service must not wait for the slow biller: " + elapsedMillis + "ms");
        assertEquals(0, wallet.confirmCalls.get());
        assertEquals(0, wallet.releaseCalls.get());
        assertEquals(1, retries.scheduled.size());
        assertEquals(1, retries.scheduled.get(0).attemptNumber());
    }

    @Test
    void walletFailureRejectsThePaymentAndNeverCallsTheBiller() {
        wallet.failWithException = true;

        PaymentResult result = service.initiatePayment(command("key-wallet-down", "100.00"));

        assertEquals(PaymentStatus.Rejected, result.status());
        assertEquals(0, biller.submitCalls.get());
        assertTrue(result.message().contains("Wallet service unavailable"));
    }

    // Lifecycle: Initiated -> Rejected is recorded when a fraud rule fails.
    @Test
    void fraudRejectionIsRecordedAsRejectedAndReplayedForTheSameKey() {
        InitiatePaymentCommand tooLarge = command("key-fraud", "20000.00");

        assertThrows(IllegalArgumentException.class, () -> service.initiatePayment(tooLarge));

        Payment stored = payments.single();
        assertEquals(PaymentStatus.Rejected, stored.getStatus());
        assertEquals(1, history.entries.size());
        assertEquals("Initiated->Rejected", history.entries.get(0));
        assertEquals(0, wallet.holdCalls.get());
        assertEquals(0, biller.submitCalls.get());

        // Same key, same request: original (Rejected) result, no second payment.
        PaymentResult replay = service.initiatePayment(tooLarge);
        assertEquals(PaymentStatus.Rejected, replay.status());
        assertEquals(1, payments.size());
    }

    // Hard case 1 under real concurrency: one payment, one charge.
    @Test
    void tenSimultaneousRequestsWithTheSameKeyReachWalletAndBillerOnlyOnce() throws Exception {
        biller.delayMillis = 100;
        biller.outcome = BillerOutcome.SUCCESS;
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<PaymentResult>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return service.initiatePayment(command("same-key", "100.00"));
            }));
        }
        ready.await();
        go.countDown();

        String reference = null;
        for (Future<PaymentResult> future : futures) {
            PaymentResult result = future.get(20, TimeUnit.SECONDS);
            if (reference == null) reference = result.paymentReference();
            assertEquals(reference, result.paymentReference());
        }
        pool.shutdownNow();

        assertEquals(1, wallet.holdCalls.get(), "wallet must be charged once");
        assertEquals(1, biller.submitCalls.get(), "biller must be called once");
        assertEquals(1, payments.size());
    }

    // Hard case 4: two payments at the same moment, balance covers only one.
    @Test
    void twoSimultaneousPaymentsWithBalanceForOneSucceedOnceAndBalanceNeverGoesNegative() throws Exception {
        buildService(new FakeWallet(new BigDecimal("120.00")));
        biller.outcome = BillerOutcome.SUCCESS;

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<PaymentResult>> futures = new ArrayList<>();
        for (String key : List.of("concurrent-a", "concurrent-b")) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return service.initiatePayment(command(key, "100.00"));
            }));
        }
        ready.await();
        go.countDown();

        int completed = 0;
        int rejected = 0;
        for (Future<PaymentResult> future : futures) {
            PaymentStatus status = future.get(20, TimeUnit.SECONDS).status();
            if (status == PaymentStatus.Completed) completed++;
            if (status == PaymentStatus.Rejected) rejected++;
        }
        pool.shutdownNow();

        assertEquals(1, completed);
        assertEquals(1, rejected);
        assertEquals(1, biller.submitCalls.get());
        assertTrue(wallet.available().signum() >= 0, "balance must never be negative");
    }

    private InitiatePaymentCommand command(String key, String amount) {
        return new InitiatePaymentCommand(10L, null, 20L, "APP", "ELECTROCO",
                "ELECTRICITY", new BigDecimal(amount), key, VerificationLevel.BASIC);
    }

    // ---------------------------------------------------------------- fakes

    static class FakeWallet implements WalletPort {
        private BigDecimal available;
        final AtomicInteger holdCalls = new AtomicInteger();
        final AtomicInteger confirmCalls = new AtomicInteger();
        final AtomicInteger releaseCalls = new AtomicInteger();
        volatile boolean failWithException;

        FakeWallet(BigDecimal available) { this.available = available; }

        synchronized BigDecimal available() { return available; }

        @Override
        public synchronized WalletHoldResult holdFunds(Long customerId, BigDecimal amount, String reference) {
            holdCalls.incrementAndGet();
            if (failWithException) throw new IllegalStateException("wallet database is down");
            if (available.compareTo(amount) < 0) {
                return new WalletHoldResult(false, null, "Insufficient balance");
            }
            available = available.subtract(amount);
            return new WalletHoldResult(true, "HOLD-" + reference, null);
        }

        @Override public void confirmHold(String holdReference) { confirmCalls.incrementAndGet(); }
        @Override public void releaseHold(String holdReference) { releaseCalls.incrementAndGet(); }
    }

    static class FakeBiller implements BillerPaymentPort {
        final AtomicInteger submitCalls = new AtomicInteger();
        volatile long delayMillis;
        volatile BillerOutcome outcome = BillerOutcome.SUCCESS;

        @Override
        public BillerPaymentResult submit(BillerPaymentCommand command) {
            submitCalls.incrementAndGet();
            try {
                if (delayMillis > 0) Thread.sleep(delayMillis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return new BillerPaymentResult(outcome, "BILLER-" + command.paymentReference(), null, null);
        }

        @Override
        public BillerPaymentResult inquire(String billerReference) {
            return new BillerPaymentResult(BillerOutcome.UNKNOWN, billerReference, null, null);
        }
    }

    static class InMemoryPayments implements PaymentRepositoryPort {
        private final Map<String, Payment> byReference = new ConcurrentHashMap<>();
        private final AtomicInteger ids = new AtomicInteger(100);

        @Override
        public Payment save(Payment payment) {
            if (payment.getPaymentId() == null) payment.assignPaymentId((long) ids.incrementAndGet());
            byReference.put(payment.getReference(), payment);
            return payment;
        }

        @Override
        public Optional<Payment> findByReference(String reference) {
            return Optional.ofNullable(byReference.get(reference));
        }

        @Override
        public void deleteByReference(String reference) { byReference.remove(reference); }

        int size() { return byReference.size(); }

        Payment single() {
            assertEquals(1, byReference.size());
            return byReference.values().iterator().next();
        }
    }

    /** Enforces the same uniqueness as UX_Idempotency_Scope (customer, operation, key). */
    static class InMemoryIdempotency implements IdempotencyPort {
        private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

        private static String id(Long customerId, String operation, String key) {
            return customerId + "|" + operation + "|" + key;
        }

        @Override
        public Optional<IdempotencyRecord> findByKey(Long customerId, String operation, String key) {
            return Optional.ofNullable(records.get(id(customerId, operation, key)));
        }

        @Override
        public IdempotencyRecord save(IdempotencyRecord record) {
            IdempotencyRecord previous = records.putIfAbsent(
                    id(record.customerId(), record.operation(), record.idempotencyKey()), record);
            if (previous != null) throw new DataIntegrityViolationException("duplicate idempotency key");
            return record;
        }

        @Override
        public void updateOriginalResponse(Long customerId, String operation, String key, String response) {
            records.computeIfPresent(id(customerId, operation, key), (k, old) -> new IdempotencyRecord(
                    old.idempotencyKey(), old.customerId(), old.operation(), old.requestFingerprint(),
                    old.paymentReference(), response, old.createdAt()));
        }
    }

    static class RecordingHistory implements PaymentStatusHistoryPort {
        final List<String> entries = Collections.synchronizedList(new ArrayList<>());

        @Override
        public void recordStatusChange(Long paymentId, String previousStatus, String newStatus, String reason) {
            entries.add(previousStatus + "->" + newStatus);
        }
    }

    static class RecordingRetries implements RetrySchedulePort {
        final List<RetrySchedule> scheduled = Collections.synchronizedList(new ArrayList<>());

        @Override public void schedule(RetrySchedule schedule) { scheduled.add(schedule); }
        @Override public List<RetrySchedule> findDueRetries(LocalDateTime currentTime) { return List.of(); }
        @Override public void remove(String paymentReference) { }
        @Override public void removeAttempt(String paymentReference, int attemptNumber) { }
    }
}
