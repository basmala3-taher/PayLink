package com.paylink.wallet.domain;

import java.math.BigDecimal;
import java.time.Instant;

/** Append-only money movement. Amount must use BigDecimal, never float/double. */
public record WalletLedgerEntry(Long id, Long walletId, LedgerEntryType type,
                                BigDecimal amount, String reference,
                                String reason, Instant createdAt) { }
