package com.molinex.platform.commercial.domain.model.queries;
public record GetSubscriptionPlanByCodeQuery(String code) {
    public GetSubscriptionPlanByCodeQuery {
        if (code == null || code.isBlank() || code.length() > 50)
            throw new IllegalArgumentException("validation.plan.code.required");
    }
}

