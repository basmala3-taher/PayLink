package com.paylink.fees.application;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Service
public class CommissionService {
    private final JdbcTemplate jdbc;
    @Autowired public CommissionService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public CommissionService() { this.jdbc = null; }

    public BigDecimal calculateCommission(BigDecimal serviceFee) {
        if (serviceFee == null || serviceFee.signum() < 0) throw new IllegalArgumentException("Service fee cannot be negative");
        return serviceFee.multiply(new BigDecimal("0.40")).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Settles the money side of a completed payment: PayLink's fee income and, for
     * agent payments, the agent commission. It runs inside the transaction that confirms
     * the wallet hold, so the customer debit, the fee income and the commission are
     * written together or not at all. Safe to call twice for the same payment.
     */
    @Transactional
    public void settleCompletedPayment(String paymentReference) {
        if (jdbc == null) throw new IllegalStateException("Database is required to settle a completed payment");
        Map<String, Object> row = jdbc.queryForMap("SELECT PaymentID, AgentID, Fee FROM Payment WHERE Reference=?", paymentReference);
        long paymentId = ((Number) row.get("PaymentID")).longValue();
        Long agentId = row.get("AgentID") == null ? null : ((Number) row.get("AgentID")).longValue();
        BigDecimal fee = (BigDecimal) row.get("Fee");

        recordPlatformEntry(paymentId, "FEE_INCOME", fee, paymentReference, "Service fee earned on completed payment");
        if (agentId == null) return;

        BigDecimal commission = calculateCommission(fee);
        if (commission.signum() == 0) return;
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM Commission WHERE PaymentID=?", Integer.class, paymentId);
        if (exists != null && exists > 0) return;
        Long walletId = jdbc.queryForObject("SELECT WalletID FROM Wallet WHERE AgentID=?", Long.class, agentId);
        jdbc.update("INSERT INTO Commission(PaymentID,AgentID,Amount,Status,CreatedAt) VALUES(?,?,?,'Credited',SYSUTCDATETIME())", paymentId, agentId, commission);
        jdbc.update("INSERT INTO WalletLedgerEntry(WalletID,EntryType,AvailableDelta,HeldDelta,Reference,Reason,CreatedAt) VALUES(?, 'AGENT_COMMISSION', ?, 0, ?, '40 percent of completed payment service fee', SYSUTCDATETIME())", walletId, commission, "COMMISSION:" + paymentReference);
        recordPlatformEntry(paymentId, "COMMISSION_PAYOUT", commission.negate(), paymentReference, "Agent commission paid out of the service fee");
    }

    private void recordPlatformEntry(long paymentId, String type, BigDecimal amount, String reference, String reason) {
        if (amount == null || amount.signum() == 0) return;
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM PlatformLedgerEntry WHERE PaymentID=? AND EntryType=?", Integer.class, paymentId, type);
        if (exists != null && exists > 0) return;
        jdbc.update("INSERT INTO PlatformLedgerEntry(PaymentID,EntryType,Amount,Reference,Reason) VALUES(?,?,?,?,?)", paymentId, type, amount, reference, reason);
    }
}
