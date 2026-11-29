package com.molinex.platform.commercial.infrastructure.integration.stripe;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanContract;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
@Component @RequiredArgsConstructor
public class VisitorCheckoutGatewayAdapter implements VisitorCheckoutGateway {
 private final SubscriptionPaymentGateway gateway;
 public void requireAvailable(){gateway.requireAvailable();}
 public HostedCheckout createVisitor(PaymentCheckout i,PlanContract c,String email){return gateway.createVisitor(i,c,email);}
 public HostedCheckout retrieve(PaymentCheckout i,String id){return gateway.retrieve(i,id);}
 public PaymentSnapshot snapshot(PaymentCheckout i,PlanContract c,String id){return gateway.snapshot(i,c,id);}
 public HostedCheckout expire(PaymentCheckout i){return gateway.expire(i);}
}
