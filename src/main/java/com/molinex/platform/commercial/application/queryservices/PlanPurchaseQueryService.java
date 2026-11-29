package com.molinex.platform.commercial.application.queryservices;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.queries.GetPlanPurchaseQuery;
import java.util.Optional;
public interface PlanPurchaseQueryService { Optional<PlanPurchase> handle(GetPlanPurchaseQuery query); }
