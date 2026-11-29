package com.molinex.platform.commercial.application.internal.queryservices;
import com.molinex.platform.commercial.application.queryservices.SubscriptionPlanQueryService;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import com.molinex.platform.commercial.domain.model.queries.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionPlanRepository;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.util.*;

@Service @RequiredArgsConstructor
public class SubscriptionPlanQueryServiceImpl implements SubscriptionPlanQueryService {
    private final SubscriptionPlanRepository plans;
    public List<SubscriptionPlan> handle(GetPlanCatalogQuery query) { return plans.findAll(); }
    public Optional<SubscriptionPlan> handle(GetSubscriptionPlanByCodeQuery query) {
        try { return plans.findByCode(PlanCode.valueOf(query.code().toUpperCase(Locale.ROOT))); }
        catch (IllegalArgumentException ex) { return Optional.empty(); }
    }
}

