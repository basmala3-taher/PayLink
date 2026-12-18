package com.paylink.wallet.application;

import com.paylink.fees.application.CommissionService;
import com.paylink.payment.application.port.out.WalletHoldResult;
import com.paylink.payment.application.port.out.WalletPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Component
public class WalletPortAdapter implements WalletPort {
    private final JdbcTemplate jdbc; private final WalletService wallets; private final CommissionService settlement;
    public WalletPortAdapter(JdbcTemplate jdbc, WalletService wallets, CommissionService settlement) { this.jdbc=jdbc; this.wallets=wallets; this.settlement=settlement; }
    @Override @Transactional
    public WalletHoldResult holdFunds(Long customerId, BigDecimal amount, String paymentReference) {
        return holdFunds(customerId, null, amount, paymentReference);
    }

    @Override @Transactional
    public WalletHoldResult holdFunds(Long customerId, Long agentId, BigDecimal amount,
                                      String paymentReference) {
        WalletService.requirePositive(amount);
        Long walletId = agentId == null
                ? wallets.walletId(customerId)
                : jdbc.queryForObject("SELECT WalletID FROM Wallet WHERE AgentID=?", Long.class, agentId);
        wallets.lockWallet(walletId);
        BigDecimal available=jdbc.queryForObject("SELECT COALESCE(SUM(AvailableDelta),0) FROM WalletLedgerEntry WHERE WalletID=?", BigDecimal.class, walletId);
        if (available.compareTo(amount)<0) return new WalletHoldResult(false, null, "Insufficient wallet balance");
        Integer duplicate=jdbc.queryForObject("SELECT COUNT(*) FROM WalletHold WHERE PaymentID=(SELECT PaymentID FROM Payment WHERE Reference=?)", Integer.class, paymentReference);
        if (duplicate!=null && duplicate>0) return new WalletHoldResult(false,null,"A hold already exists for this payment");
        Long paymentId=jdbc.queryForObject("SELECT PaymentID FROM Payment WHERE Reference=?", Long.class, paymentReference);
        jdbc.update("INSERT INTO WalletHold(WalletID,PaymentID,Amount,Status,CreatedAt) VALUES (?,?,?,'Held',SYSUTCDATETIME())",walletId,paymentId,amount);
        jdbc.update("INSERT INTO WalletLedgerEntry(WalletID,EntryType,AvailableDelta,HeldDelta,Reference,Reason,CreatedAt) VALUES (?, 'HOLD', ?, ?, ?, 'Funds reserved for payment', SYSUTCDATETIME())",walletId,amount.negate(),amount,paymentReference);
        return new WalletHoldResult(true,paymentReference,null);
    }
    @Override @Transactional public void confirmHold(String holdReference) {
        Long walletId=walletIdForHold(holdReference); wallets.lockWallet(walletId);
        int updated=jdbc.update("UPDATE WalletHold SET Status='Committed', ReleasedAt=SYSUTCDATETIME() WHERE PaymentID=(SELECT PaymentID FROM Payment WHERE Reference=?) AND Status='Held'",holdReference);
        if(updated==0) return;
        BigDecimal amount=holdAmount(holdReference);
        jdbc.update("INSERT INTO WalletLedgerEntry(WalletID,EntryType,AvailableDelta,HeldDelta,Reference,Reason,CreatedAt) VALUES (?, 'PAYMENT_DEBIT', 0, ?, ?, 'Payment completed; held funds consumed', SYSUTCDATETIME())",walletId,amount.negate(),holdReference);
        settlement.settleCompletedPayment(holdReference);
    }
    @Override @Transactional public void releaseHold(String holdReference) {
        Long walletId=walletIdForHold(holdReference); wallets.lockWallet(walletId);
        BigDecimal amount=holdAmount(holdReference);
        int updated=jdbc.update("UPDATE WalletHold SET Status='Released', ReleasedAt=SYSUTCDATETIME() WHERE PaymentID=(SELECT PaymentID FROM Payment WHERE Reference=?) AND Status='Held'",holdReference);
        if(updated==0) return;
        jdbc.update("INSERT INTO WalletLedgerEntry(WalletID,EntryType,AvailableDelta,HeldDelta,Reference,Reason,CreatedAt) VALUES (?, 'HOLD_RELEASE', ?, ?, ?, 'Payment hold released', SYSUTCDATETIME())",walletId,amount,amount.negate(),holdReference);
    }
    private Long walletIdForHold(String ref) { return jdbc.queryForObject("SELECT WalletID FROM WalletHold WHERE PaymentID=(SELECT PaymentID FROM Payment WHERE Reference=?)",Long.class,ref); }
    private BigDecimal holdAmount(String ref) { return jdbc.queryForObject("SELECT Amount FROM WalletHold WHERE PaymentID=(SELECT PaymentID FROM Payment WHERE Reference=?)",BigDecimal.class,ref); }
}
