package com.molinex.platform.commercial.domain.model.events;
import java.time.Instant;
public record SubscriptionCancellationChanged(Long subscriptionId, Long millId, Instant effectiveAt, Instant occurredAt) {}
