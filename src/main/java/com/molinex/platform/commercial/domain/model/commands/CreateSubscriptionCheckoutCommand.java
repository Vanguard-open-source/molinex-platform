package com.molinex.platform.commercial.domain.model.commands;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
public record CreateSubscriptionCheckoutCommand(SubscriptionId subscriptionId) {
    public CreateSubscriptionCheckoutCommand {
        if (subscriptionId == null) throw new IllegalArgumentException("validation.subscription.id.positive");
    }
}
