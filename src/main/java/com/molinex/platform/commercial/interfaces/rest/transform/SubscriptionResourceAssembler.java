package com.molinex.platform.commercial.interfaces.rest.transform;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.interfaces.rest.resources.SubscriptionResource;
import java.util.Locale;
public final class SubscriptionResourceAssembler {
    private SubscriptionResourceAssembler() {}
    public static SubscriptionResource toResource(Subscription subscription, Locale locale) {
        return new SubscriptionResource(subscription.getId().value(), subscription.getMillId().value(),
                subscription.getContract().planCode(), SubscriptionPlanResourceAssembler.price(subscription.getContract().price()),
                SubscriptionPlanResourceAssembler.features(subscription.getContract().features(), locale),
                subscription.getStatus(), subscription.getRequestedAt(), subscription.getActivatedAt(),
                subscription.getCurrentPeriod() == null ? null : subscription.getCurrentPeriod().start(),
                subscription.getCurrentPeriod() == null ? null : subscription.getCurrentPeriod().end(), subscription.getEndedAt(),
                subscription.isCancellationScheduled(),subscription.getCancellationEffectiveAt());
    }
}

