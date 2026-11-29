package com.molinex.platform.commercial.application.queryservices;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.queries.*;
import java.util.List;
import java.util.Optional;
public interface SubscriptionPlanQueryService {
    List<SubscriptionPlan> handle(GetPlanCatalogQuery query);
    Optional<SubscriptionPlan> handle(GetSubscriptionPlanByCodeQuery query);
}

