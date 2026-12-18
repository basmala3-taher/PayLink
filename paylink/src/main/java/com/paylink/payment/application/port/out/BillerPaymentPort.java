package com.paylink.payment.application.port.out;

public interface BillerPaymentPort {

    BillerPaymentResult submit(BillerPaymentCommand command);

    BillerPaymentResult inquire(String billerReference);
}
