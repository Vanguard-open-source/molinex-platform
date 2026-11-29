package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanContract;
public interface VisitorCheckoutGateway {
 void requireAvailable();
 HostedCheckout createVisitor(PaymentCheckout intent,PlanContract contract,String email);
 HostedCheckout retrieve(PaymentCheckout intent,String id);
 PaymentSnapshot snapshot(PaymentCheckout intent,PlanContract contract,String id);
 HostedCheckout expire(PaymentCheckout intent);
}
