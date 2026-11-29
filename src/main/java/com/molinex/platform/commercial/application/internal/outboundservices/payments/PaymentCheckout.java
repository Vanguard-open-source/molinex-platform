package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import java.time.Instant;
import java.util.UUID;
/** Durable provider correlation and idempotency intent, committed before the external request. */
public record PaymentCheckout(UUID key, long millId, long subscriptionId, Instant createdAt,
                              String sessionId, String url, Instant expiresAt) {
    public static PaymentCheckout forPurchase(com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase p) {
        return new PaymentCheckout(p.getId(),0,0,p.getCreatedAt(),p.getSessionId(),p.getCheckoutUrl(),p.getExpiresAt());
    }
    public static PaymentCheckout intent(long millId, long subscriptionId) {
        return new PaymentCheckout(UUID.randomUUID(), millId, subscriptionId, Instant.now(), null, null, null);
    }
    public PaymentCheckout linked(HostedCheckout session) {
        if (sessionId != null && !sessionId.equals(session.id())) throw new PaymentGatewayException();
        return new PaymentCheckout(key, millId, subscriptionId, createdAt, session.id(), session.url(), session.expiresAt());
    }
}
