package com.paylink.billerintegration.adapter;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BillInquiryResultTest {
    @Test void rejectsMissingOrNonPositiveBillerAmount() {
        assertThrows(IllegalArgumentException.class, () -> new BillInquiryResult(null, "R1", "Bill"));
        assertThrows(IllegalArgumentException.class, () -> new BillInquiryResult(new BigDecimal("0.00"), "R1", "Bill"));
    }
    @Test void normalizesOptionalText() {
        BillInquiryResult result = new BillInquiryResult(new BigDecimal("10.00"), null, null);
        assertEquals("", result.billerReference());
        assertEquals("", result.description());
    }
}
