package com.paylink.billerintegration.adapter;

import java.math.BigDecimal;

public record BillInquiryResult(BigDecimal amount, String billerReference, String description) {
    public BillInquiryResult {
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Biller returned an invalid bill amount");
        billerReference = billerReference == null ? "" : billerReference;
        description = description == null ? "" : description;
    }
}
