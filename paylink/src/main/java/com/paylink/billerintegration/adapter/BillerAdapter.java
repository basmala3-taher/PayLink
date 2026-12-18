package com.paylink.billerintegration.adapter;
import com.paylink.payment.application.port.out.BillerPaymentCommand;
import com.paylink.payment.application.port.out.BillerPaymentResult;

/** Provider-specific adapter contract. */
public interface BillerAdapter {
    String billerCode();
    BillerPaymentResult submit(BillerPaymentCommand command);
    BillerPaymentResult inquire(String billerReference);
    default BillInquiryResult inquireBill(String customerInput, String serviceCode) {
        throw new UnsupportedOperationException("Bill inquiry is not supported by this adapter");
    }
}
