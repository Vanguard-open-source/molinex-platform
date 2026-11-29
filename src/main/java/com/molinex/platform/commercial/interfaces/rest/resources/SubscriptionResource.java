package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import java.time.Instant;
import java.util.List;
public record SubscriptionResource(Long id, Long millId, PlanCode planCode, PlanPriceResource price,
        List<PlanFeatureResource> features, SubscriptionStatus status, Instant requestedAt,
        Instant activatedAt, Instant periodStart, Instant periodEnd, Instant endedAt,
        boolean cancellationScheduled, Instant cancellationEffectiveAt) {}

