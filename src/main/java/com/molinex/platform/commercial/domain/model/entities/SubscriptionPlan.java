package com.molinex.platform.commercial.domain.model.entities;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import java.util.Optional;
import java.util.Set;

/** Read-only catalog entity identified by its stable business code. */
public final class SubscriptionPlan {
    private final PlanCode code;
    private final PlanPrice price;
    private final Set<PlanFeature> features;
    public SubscriptionPlan(PlanCode code, PlanPrice price, Set<PlanFeature> features) {
        if (code == null) throw new IllegalArgumentException("validation.plan.code.required");
        if (features == null || features.isEmpty() || features.stream().anyMatch(java.util.Objects::isNull))
            throw new IllegalArgumentException("validation.plan.features.required");
        this.code = code;
        this.price = price;
        this.features = Set.copyOf(features);
    }
    public PlanCode code() { return code; }
    public Optional<PlanPrice> price() { return Optional.ofNullable(price); }
    public Set<PlanFeature> features() { return features; }
}

