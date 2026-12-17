package com.paylink.accounts.application;

import com.paylink.accounts.domain.Customer;
import com.paylink.accounts.domain.VerificationLevel;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

@Service
public class AccountService {
    private final JdbcTemplate jdbc;
    public AccountService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public Customer register(String name, String phone) { return register(name, phone, null); }

    @Transactional
    public Customer register(String name, String phone, String email) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required");
        if (phone == null || !phone.matches("\\+?[0-9]{8,15}")) throw new IllegalArgumentException("A valid phone number is required");
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM Customer WHERE Phone = ?", Integer.class, phone);
        if (exists != null && exists > 0) throw new IllegalArgumentException("Phone number is already registered");
        Long id = jdbc.queryForObject("INSERT INTO Customer(Name, Phone, VerificationLevel, Blocked, Email) VALUES (?, ?, 'Basic', 0, ?); SELECT CAST(SCOPE_IDENTITY() AS BIGINT)", Long.class, name.trim(), phone, email);
        jdbc.update("INSERT INTO Wallet(CustomerID, AvailableBalance, HeldBalance, Currency) VALUES (?, 0, 0, 'EGP')", id);
        return findById(id);
    }

    public Customer findById(Long id) {
        return jdbc.queryForObject("SELECT CustomerID, Name, Phone, VerificationLevel, Blocked FROM Customer WHERE CustomerID = ?",
                (rs, row) -> map(rs), id);
    }

    @Transactional
    public Customer upgradeToVerified(Long customerId) {
        int changed = jdbc.update("UPDATE Customer SET VerificationLevel='Verified' WHERE CustomerID=?", customerId);
        if (changed == 0) throw new IllegalArgumentException("Customer not found: " + customerId);
        return findById(customerId);
    }


    @Transactional
    public Customer setBlocked(Long customerId, boolean blocked, String reason) {
        int changed = jdbc.update(
                "UPDATE Customer SET Blocked=?, BlockedUntil=CASE WHEN ?=0 THEN NULL ELSE BlockedUntil END WHERE CustomerID=?",
                blocked, blocked, customerId);
        if (changed == 0) throw new IllegalArgumentException("Customer not found: " + customerId);
        jdbc.update("INSERT INTO AuditLog(CustomerID,Action,PerformedBy,Timestamp,Reason) VALUES(?,?,?,?,?)",
                customerId, blocked ? "ACCOUNT_BLOCKED" : "ACCOUNT_UNBLOCKED", "SUPPORT", java.sql.Timestamp.from(Instant.now()),
                reason == null || reason.isBlank() ? "Support account status change" : reason);
        return findById(customerId);
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(rs.getLong("CustomerID"), rs.getString("Name"), rs.getString("Phone"),
                VerificationLevel.valueOf(rs.getString("VerificationLevel").toUpperCase()), rs.getBoolean("Blocked"), Instant.now());
    }
}
