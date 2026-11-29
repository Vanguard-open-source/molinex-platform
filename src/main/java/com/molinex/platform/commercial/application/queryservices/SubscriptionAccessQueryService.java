package com.molinex.platform.commercial.application.queryservices;
import com.molinex.platform.commercial.domain.model.queries.CheckSubscriptionFeatureQuery;
import com.molinex.platform.commercial.domain.model.queries.GetSubscriptionAccessQuery;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanFeature;
import java.util.Set;
public interface SubscriptionAccessQueryService {
    boolean handle(CheckSubscriptionFeatureQuery query);
    Set<PlanFeature> handle(GetSubscriptionAccessQuery query);
}
