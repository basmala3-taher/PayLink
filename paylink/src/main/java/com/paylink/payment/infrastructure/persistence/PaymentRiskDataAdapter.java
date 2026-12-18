package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.application.port.out.DailyPaymentTotalPort;
import com.paylink.payment.application.port.out.VelocityPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.paylink.payment.fraud.VerificationLevel;

@Repository
public class PaymentRiskDataAdapter implements DailyPaymentTotalPort, VelocityPort {
    private final PaymentJpaRepository payments;
    private final JdbcTemplate jdbcTemplate;

    public PaymentRiskDataAdapter(PaymentJpaRepository payments, JdbcTemplate jdbcTemplate) {
        this.payments = payments;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public VerificationLevel getVerificationLevel(Long customerId, VerificationLevel fallback) {
        String level = jdbcTemplate.queryForObject(
                "SELECT VerificationLevel FROM dbo.Customer WHERE CustomerID = ?",
                String.class, Math.toIntExact(customerId));
        return VerificationLevel.valueOf(level.toUpperCase(java.util.Locale.ROOT));
    }

    @Override
    public BigDecimal getTotalPaymentsSince(Long customerId, LocalDateTime startOfDay) {
        return payments.sumCountedPaymentAmountsSince(Math.toIntExact(customerId), startOfDay);
    }

    @Override
    public int countPaymentsSince(Long customerId, LocalDateTime since) {
        return Math.toIntExact(payments.countByCustomerIdAndCreatedAtGreaterThanEqual(
                Math.toIntExact(customerId), since));
    }

    @Override
    public LocalDateTime findBlockedUntil(Long customerId) {
        return jdbcTemplate.query(
                "SELECT Blocked, BlockedUntil FROM dbo.Customer WHERE CustomerID = ?",
                rs -> {
                    if (!rs.next()) return null;
                    if (rs.getBoolean("Blocked")) {
                        return LocalDateTime.of(9999, 12, 31, 23, 59, 59);
                    }
                    java.sql.Timestamp blockedUntil = rs.getTimestamp("BlockedUntil");
                    return blockedUntil == null ? null : blockedUntil.toLocalDateTime();
                },
                Math.toIntExact(customerId));
    }

    @Override
    public void blockCustomer(Long customerId, LocalDateTime blockedUntil) {
        jdbcTemplate.update(
                "UPDATE dbo.Customer SET BlockedUntil = ? WHERE CustomerID = ?",
                java.sql.Timestamp.valueOf(blockedUntil), Math.toIntExact(customerId));
    }
}
