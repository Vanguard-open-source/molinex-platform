package com.molinex.platform.commercial.interfaces.rest.transform;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.HostedCheckout;
import com.molinex.platform.commercial.interfaces.rest.resources.PlanPurchaseCheckoutResource;
public final class PlanPurchaseCheckoutResourceAssembler {
 private PlanPurchaseCheckoutResourceAssembler(){}
 public static PlanPurchaseCheckoutResource toResource(HostedCheckout checkout){return new PlanPurchaseCheckoutResource(checkout.url(),checkout.expiresAt());}
}
