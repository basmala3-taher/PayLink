
package com.paylink.payment.domain;

public enum PaymentStatus {
    Initiated,
    FundsHeld,
    SentToBiller,
    Completed,
    Failed,
    Unknown,
    Rejected,
    Refunded
}
