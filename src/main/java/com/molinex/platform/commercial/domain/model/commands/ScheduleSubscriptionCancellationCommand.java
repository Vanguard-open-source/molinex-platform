package com.molinex.platform.commercial.domain.model.commands;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
public record ScheduleSubscriptionCancellationCommand(SubscriptionId subscriptionId) {
    public ScheduleSubscriptionCancellationCommand {
        if(subscriptionId==null)throw new IllegalArgumentException("validation.identity.required");
    }
}
