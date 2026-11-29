package com.molinex.platform.commercial.domain.model.events;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionStatus;
import java.time.Instant;
public record SubscriptionStatusChanged(Long subscriptionId, Long millId, SubscriptionStatus status, Instant occurredAt) {}

