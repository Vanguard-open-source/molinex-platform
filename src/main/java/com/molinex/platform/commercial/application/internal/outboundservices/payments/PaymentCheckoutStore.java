package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import java.util.*;
/** Integration routing store, not an unscoped subscription repository. No HTTP query exposes it. */
public interface PaymentCheckoutStore {
    Optional<PaymentCheckout> find(long millId, long subscriptionId);
    Optional<PaymentCheckout> find(UUID correlationKey);
    PaymentCheckout save(PaymentCheckout checkout);
    boolean processed(String eventId);
    void markProcessed(String eventId, UUID correlationKey);
}
