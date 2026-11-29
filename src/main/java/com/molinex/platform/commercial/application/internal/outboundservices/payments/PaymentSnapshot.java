package com.molinex.platform.commercial.application.internal.outboundservices.payments;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionPeriod;
import java.time.Instant;
/** Provider statuses are translated by the adapter; no provider JSON crosses into the domain. */
public record PaymentSnapshot(String subscriptionReference, State state, SubscriptionPeriod period, Instant cancellationEffectiveAt) {
    public PaymentSnapshot(String subscriptionReference, State state, SubscriptionPeriod period) {
        this(subscriptionReference,state,period,null);
    }
    public enum State { PENDING, PAID, PAST_DUE, CANCELED, EXPIRED }
}
