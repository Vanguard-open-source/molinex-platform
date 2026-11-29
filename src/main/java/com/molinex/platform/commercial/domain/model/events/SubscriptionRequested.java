package com.molinex.platform.commercial.domain.model.events;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import java.time.Instant;
public record SubscriptionRequested(Long subscriptionId, Long millId, PlanCode planCode, Instant requestedAt) {}

