package com.paylink.wallet.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.paylink.fees.application.CommissionService;
import com.paylink.payment.application.port.out.WalletHoldResult;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs the real wallet SQL against a real SQL Server (not mocks, not H2).
 * Skipped unless PAYLINK_IT_JDBC_URL is set, so the normal build stays fast:
 *
 *   docker compose up -d db && docker compose run --rm db-init
 *   PAYLINK_IT_JDBC_URL="jdbc:sqlserver://localhost:1433;databaseName=PayLinkDB;encrypt=true;trustServerCertificate=true" \
 *   PAYLINK_IT_DB_PASSWORD='YourStrong!Passw0rd' \
 *   mvn -f paylink/pom.xml test -Dtest=SqlServerWalletIntegrationTest
 */
@EnabledIfEnvironmentVariable(named = "PAYLINK_IT_JDBC_URL", matches = ".+")
class SqlServerWalletIntegrationTest {

    private static JdbcTemplate jdbc;
    private static WalletService wallets;
    private static WalletPortAdapter adapter;
    private static TransactionTemplate tx;
    private static long serviceId;

    @BeforeAll
    static void connect() {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                System.getenv("PAYLINK_IT_JDBC_URL"),
                System.getenv().getOrDefault("PAYLINK_IT_DB_USER", "sa"),
                System.getenv("PAYLINK_IT_DB_PASSWORD"));
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
        jdbc = new JdbcTemplate(ds);
        wallets = new WalletService(jdbc);
        adapter = new WalletPortAdapter(jdbc, wallets, new CommissionService(jdbc));
        tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
        serviceId = jdbc.queryForObject("SELECT TOP 1 ServiceID FROM [Service] ORDER BY ServiceID", Long.class);
    }

    private long newCustomerWithBalance(String balance) {
        String phone = "+20" + Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000_000L);
        Long id = jdbc.queryForObject(
                "INSERT INTO Customer(Name,Phone,VerificationLevel,Blocked) VALUES('IT customer',?, 'Basic', 0); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)",
                Long.class, phone);
        jdbc.update("INSERT INTO Wallet(CustomerID,AvailableBalance,HeldBalance,Currency) VALUES(?,0,0,'EGP')", id);
        wallets.topUp(id, new BigDecimal(balance), "IT-TOPUP-" + UUID.randomUUID());
        return id;
    }

    private String newPayment(long customerId, String amount, String fee) {
        String reference = "IT-" + UUID.randomUUID();
        BigDecimal total = new BigDecimal(amount).add(new BigDecimal(fee));
        jdbc.update("INSERT INTO Payment(CustomerID,ServiceID,Channel,Amount,Fee,TotalAmount,Status,Reference,CreatedAt) VALUES(?,?, 'APP',?,?,?, 'Initiated',?,SYSUTCDATETIME())",
                customerId, serviceId, new BigDecimal(amount), new BigDecimal(fee), total, reference);
        return reference;
    }

    @Test
    void twoSimultaneousHoldsWithBalanceForOneAcceptExactlyOneAndNeverGoNegative() throws Exception {
        long customerId = newCustomerWithBalance("100.00");
        String first = newPayment(customerId, "77.50", "2.50");
        String second = newPayment(customerId, "77.50", "2.50");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<WalletHoldResult>> results = new ArrayList<>();
        for (String reference : List.of(first, second)) {
            results.add(pool.submit(() -> {
                start.await();
                return tx.execute(status -> adapter.holdFunds(customerId, new BigDecimal("80.00"), reference));
            }));
        }
        start.countDown();
        int accepted = 0;
        for (Future<WalletHoldResult> result : results) {
            if (result.get().accepted()) {
                accepted++;
            }
        }
        pool.shutdown();

        assertEquals(1, accepted, "exactly one of the two payments may get the money");
        WalletService.Balance balance = wallets.getBalance(customerId);
        assertEquals(0, new BigDecimal("20.00").compareTo(balance.available()));
        assertEquals(0, new BigDecimal("80.00").compareTo(balance.held()));
        assertTrue(balance.available().signum() >= 0, "available balance must never be negative");
    }

    @Test
    void confirmingAHoldRecordsFeeIncomeOnceAndConsumesTheHeldMoney() {
        long customerId = newCustomerWithBalance("100.00");
        String reference = newPayment(customerId, "50.00", "2.50");

        assertTrue(tx.execute(status -> adapter.holdFunds(customerId, new BigDecimal("52.50"), reference)).accepted());
        tx.executeWithoutResult(status -> adapter.confirmHold(reference));
        tx.executeWithoutResult(status -> adapter.confirmHold(reference)); // duplicate confirmation

        WalletService.Balance balance = wallets.getBalance(customerId);
        assertEquals(0, new BigDecimal("47.50").compareTo(balance.available()));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance.held()));
        Integer feeRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM PlatformLedgerEntry l JOIN Payment p ON p.PaymentID=l.PaymentID WHERE p.Reference=? AND l.EntryType='FEE_INCOME' AND l.Amount=2.50",
                Integer.class, reference);
        assertEquals(1, feeRows);
        Integer audited = jdbc.queryForObject(
                "SELECT COUNT(*) FROM AuditLog a JOIN Payment p ON p.PaymentID=a.PaymentID WHERE p.Reference=? AND a.Action='PLATFORM_FEE_INCOME'",
                Integer.class, reference);
        assertEquals(1, audited);
    }

    @Test
    void releasingAHoldReturnsTheMoneyAndRecordsNoFeeIncome() {
        long customerId = newCustomerWithBalance("100.00");
        String reference = newPayment(customerId, "50.00", "2.50");

        assertTrue(tx.execute(status -> adapter.holdFunds(customerId, new BigDecimal("52.50"), reference)).accepted());
        tx.executeWithoutResult(status -> adapter.releaseHold(reference));

        WalletService.Balance balance = wallets.getBalance(customerId);
        assertEquals(0, new BigDecimal("100.00").compareTo(balance.available()));
        assertEquals(0, BigDecimal.ZERO.compareTo(balance.held()));
        Integer feeRows = jdbc.queryForObject(
                "SELECT COUNT(*) FROM PlatformLedgerEntry l JOIN Payment p ON p.PaymentID=l.PaymentID WHERE p.Reference=?",
                Integer.class, reference);
        assertEquals(0, feeRows);
    }
}
