package com.molinex.platform.commercial.domain.model.queries;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
public record GetSubscriptionByIdQuery(SubscriptionId id) {
    public GetSubscriptionByIdQuery {
        if (id == null) throw new IllegalArgumentException("validation.subscription.id.positive");
    }
}

