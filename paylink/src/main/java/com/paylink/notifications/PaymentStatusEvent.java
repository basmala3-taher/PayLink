package com.paylink.notifications;
public record PaymentStatusEvent(long paymentId,long customerId,String customerPhone,String customerEmail,String status,String reason) {
 public PaymentStatusEvent(long paymentId,long customerId,String customerPhone,String status,String reason){this(paymentId,customerId,customerPhone,null,status,reason);}
}
