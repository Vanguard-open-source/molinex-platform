package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanContract;
public interface SubscriptionPaymentGateway {
    default HostedCheckout createVisitor(PaymentCheckout intent, com.molinex.platform.commercial.domain.model.valueobjects.PlanContract contract, String email) { throw new PaymentGatewayException(); }
    void requireAvailable();
    HostedCheckout create(PaymentCheckout intent, PlanContract contract);
    HostedCheckout retrieve(PaymentCheckout intent, String sessionId);
    HostedCheckout expire(PaymentCheckout intent);
    PaymentSnapshot snapshot(PaymentCheckout intent, PlanContract contract, String providerSubscriptionId);
    PaymentSnapshot scheduleCancellation(PaymentCheckout intent, PlanContract contract, String providerSubscriptionId);
}
