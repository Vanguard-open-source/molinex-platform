package com.molinex.platform.shared;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.*;
import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import org.springframework.context.ApplicationContext;
import org.springframework.transaction.support.TransactionTemplate;
import java.time.Instant;
import java.util.UUID;

/** Explicit paid test data for pre-existing operational scenarios; never a production activation path. */
public final class PaidSubscriptionFixtures {
    private PaidSubscriptionFixtures() {}
    public static void enterprise(ApplicationContext context,long millId) {
        try(var scope=MillContext.open(millId)) {
            context.getBean(TransactionTemplate.class).executeWithoutResult(tx->{
                var subscriptions=context.getBean(SubscriptionRepository.class);
                if(subscriptions.findCurrent().isPresent())return;
                var plan=context.getBean(SubscriptionPlanRepository.class).findByCode(PlanCode.ENTERPRISE).orElseThrow();
                var now=Instant.now();
                var subscription=subscriptions.save(Subscription.request(new SubscribedMillId(millId),
                        new PlanContract(plan.code(),plan.price().orElseThrow(),plan.features()),now.minusSeconds(10)));
                subscription.activate(new ExternalSubscriptionReference("sub_fixture_"+UUID.randomUUID().toString().replace("-","")),
                        new SubscriptionPeriod(now.minusSeconds(5),now.plusSeconds(86400)),now);
                subscriptions.save(subscription);
            });
        }
    }
}
