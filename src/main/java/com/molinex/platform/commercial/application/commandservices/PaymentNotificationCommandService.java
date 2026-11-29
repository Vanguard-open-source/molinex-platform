package com.molinex.platform.commercial.application.commandservices;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.VerifiedPaymentNotification;
public interface PaymentNotificationCommandService {
    void handle(VerifiedPaymentNotification notification);
}
