package com.molinex.platform.commercial.domain.model.valueobjects;
import java.util.Set;

/** Immutable commercial conditions selected from the server catalog, preserved for this subscription. */
public record PlanContract(PlanCode planCode, PlanPrice price, Set<PlanFeature> features) {
    public PlanContract {
        if (planCode == null) throw new IllegalArgumentException("validation.plan.code.required");
        if (price == null) throw new IllegalArgumentException("validation.plan.price.required");
        if (features == null || features.isEmpty() || features.stream().anyMatch(java.util.Objects::isNull))
            throw new IllegalArgumentException("validation.plan.features.required");
        features = Set.copyOf(features);
    }
}

