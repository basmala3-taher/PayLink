package com.paylink.notifications;
public record PaymentEvent(long paymentId,long customerId,String customerPhone,String customerEmail,String status,String reason) {}
