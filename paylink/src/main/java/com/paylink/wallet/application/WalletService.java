package com.paylink.wallet.application;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class WalletService {
    private final JdbcTemplate jdbc;
    public WalletService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record Balance(BigDecimal available, BigDecimal held, String currency) {}
    public Balance getBalance(Long customerId) {
        return jdbc.queryForObject("SELECT w.WalletID, w.Currency FROM Wallet w WHERE w.CustomerID=?", (rs, n) -> {
            Long walletId=rs.getLong("WalletID");
            BigDecimal available=jdbc.queryForObject("SELECT COALESCE(SUM(AvailableDelta),0) FROM WalletLedgerEntry WHERE WalletID=?", BigDecimal.class, walletId);
            BigDecimal held=jdbc.queryForObject("SELECT COALESCE(SUM(HeldDelta),0) FROM WalletLedgerEntry WHERE WalletID=?", BigDecimal.class, walletId);
            return new Balance(available, held, rs.getString("Currency"));
        }, customerId);
    }
    public List<Map<String,Object>> history(Long customerId) {
        return jdbc.queryForList("SELECT l.EntryID, l.EntryType, l.AvailableDelta, l.HeldDelta, l.Reference, l.Reason, l.CreatedAt FROM WalletLedgerEntry l JOIN Wallet w ON w.WalletID=l.WalletID WHERE w.CustomerID=? ORDER BY l.EntryID DESC", customerId);
    }
    @Transactional
    public void topUp(Long customerId, BigDecimal amount, String reference) {
        requirePositive(amount); Long walletId=walletId(customerId); lockWallet(walletId);
        jdbc.update("INSERT INTO WalletLedgerEntry(WalletID,EntryType,AvailableDelta,HeldDelta,Reference,Reason,CreatedAt) VALUES (?, 'TOP_UP', ?, 0, ?, 'Wallet top-up', SYSUTCDATETIME())", walletId, amount, reference);
    }
    Long walletId(Long customerId) { return jdbc.queryForObject("SELECT WalletID FROM Wallet WHERE CustomerID=?", Long.class, customerId); }
    void lockWallet(Long walletId) { jdbc.update("UPDATE Wallet SET AvailableBalance=AvailableBalance WHERE WalletID=?", walletId); }
    static void requirePositive(BigDecimal amount) { if (amount == null || amount.scale() > 2 || amount.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be positive and have at most 2 decimal places"); }
}
