package com.paylink.accounts.domain;

import java.time.Instant;

/** Immutable customer domain model. */
public record Customer(Long id, String name, String phone,
                       VerificationLevel verificationLevel, boolean blocked,
                       Instant createdAt) { }
