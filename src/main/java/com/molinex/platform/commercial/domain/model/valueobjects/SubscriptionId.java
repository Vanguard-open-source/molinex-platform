package com.molinex.platform.commercial.domain.model.valueobjects;
public record SubscriptionId(Long value) {
    public SubscriptionId {
        if (value == null || value <= 0) throw new IllegalArgumentException("validation.subscription.id.positive");
    }
}

