package com.molinex.platform.commercial.domain.repositories;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import java.util.List;
import java.util.Optional;
public interface SubscriptionPlanRepository {
    List<SubscriptionPlan> findAll();
    Optional<SubscriptionPlan> findByCode(PlanCode code);
}

