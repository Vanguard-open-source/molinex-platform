package com.molinex.platform.commercial.application.queryservices;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.queries.*;
import java.util.List;
import java.util.Optional;
public interface SubscriptionQueryService {
    List<Subscription> handle(GetSubscriptionsQuery query);
    Optional<Subscription> handle(GetCurrentSubscriptionQuery query);
    Optional<Subscription> handle(GetSubscriptionByIdQuery query);
}

