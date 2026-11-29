package com.molinex.platform.commercial.domain.model.valueobjects;
public record SubscribedMillId(Long value) {
    public SubscribedMillId {
        if (value == null || value <= 0) throw new IllegalArgumentException("validation.subscription.mill.required");
    }
}

