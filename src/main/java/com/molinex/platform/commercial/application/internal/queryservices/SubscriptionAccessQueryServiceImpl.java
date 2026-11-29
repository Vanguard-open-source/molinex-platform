package com.molinex.platform.commercial.application.internal.queryservices;
import com.molinex.platform.commercial.application.queryservices.SubscriptionAccessQueryService;
import com.molinex.platform.commercial.domain.model.queries.CheckSubscriptionFeatureQuery;
import com.molinex.platform.commercial.domain.model.queries.GetSubscriptionAccessQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanFeature;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Set;
@Service @RequiredArgsConstructor @Transactional(readOnly=true)
public class SubscriptionAccessQueryServiceImpl implements SubscriptionAccessQueryService {
    private final SubscriptionRepository subscriptions;
    public boolean handle(CheckSubscriptionFeatureQuery query) {
        return subscriptions.findCurrent().map(subscription->subscription.grantsFeatureAt(query.feature(),Instant.now())).orElse(false);
    }
    public Set<PlanFeature> handle(GetSubscriptionAccessQuery query) {
        var at=Instant.now();
        return subscriptions.findCurrent().filter(subscription->subscription.grantsAccessAt(at))
                .map(subscription->subscription.getContract().features()).orElseGet(Set::of);
    }
}
