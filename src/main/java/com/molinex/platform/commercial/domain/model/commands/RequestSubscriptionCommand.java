package com.molinex.platform.commercial.domain.model.commands;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
public record RequestSubscriptionCommand(PlanCode planCode) {
    public RequestSubscriptionCommand {
        if (planCode == null) throw new IllegalArgumentException("validation.plan.code.required");
    }
}

