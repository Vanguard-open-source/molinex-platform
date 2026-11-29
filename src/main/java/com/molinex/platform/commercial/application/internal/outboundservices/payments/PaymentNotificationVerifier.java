package com.molinex.platform.commercial.application.internal.outboundservices.payments;
public interface PaymentNotificationVerifier {
    VerifiedPaymentNotification verify(byte[] rawPayload,String signature);
}
