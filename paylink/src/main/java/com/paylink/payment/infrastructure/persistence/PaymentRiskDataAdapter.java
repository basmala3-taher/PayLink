package com.paylink.payment.infrastructure.persistence;

import com.paylink.payment.application.port.out.DailyPaymentTotalPort;
import com.paylink.payment.application.port.out.VelocityPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public class PaymentRiskDataAdapter implements DailyPaymentTotalPort, VelocityPort {
    private final PaymentJpaRepository payments;
    private final JdbcTemplate jdbcTemplate;

    public PaymentRiskDataAdapter(PaymentJpaRepository payments, JdbcTemplate jdbcTemplate) {
        this.payments = payments;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public BigDecimal getTotalPaymentsSince(Long customerId, LocalDateTime startOfDay) {
        return payments.sumNonRejectedTotalSince(Math.toIntExact(customerId), startOfDay);
    }

    @Override
    public int countPaymentsSince(Long customerId, LocalDateTime since) {
        return Math.toIntExact(payments.countByCustomerIdAndCreatedAtGreaterThanEqual(
                Math.toIntExact(customerId), since));
    }

    @Override
    public LocalDateTime findBlockedUntil(Long customerId) {
        return jdbcTemplate.query(
                "SELECT BlockedUntil FROM dbo.Customer WHERE CustomerID = ?",
                rs -> rs.next() ? rs.getTimestamp(1) == null ? null
                        : rs.getTimestamp(1).toLocalDateTime() : null,
                Math.toIntExact(customerId));
    }

    @Override
    public void blockCustomer(Long customerId, LocalDateTime blockedUntil) {
        jdbcTemplate.update(
                "UPDATE dbo.Customer SET BlockedUntil = ? WHERE CustomerID = ?",
                java.sql.Timestamp.valueOf(blockedUntil), Math.toIntExact(customerId));
    }
}
