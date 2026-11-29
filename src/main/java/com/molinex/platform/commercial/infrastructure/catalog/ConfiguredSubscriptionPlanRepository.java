package com.molinex.platform.commercial.infrastructure.catalog;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionPlanRepository;
import com.molinex.platform.commercial.infrastructure.configuration.PlanCatalogProperties;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class ConfiguredSubscriptionPlanRepository implements SubscriptionPlanRepository {
    private final Map<PlanCode, SubscriptionPlan> catalog;
    public ConfiguredSubscriptionPlanRepository(PlanCatalogProperties properties) {
        var plans = new EnumMap<PlanCode, SubscriptionPlan>(PlanCode.class);
        for (var code : PlanCode.values()) {
            var configuredPrice = properties.getPrices().get(code);
            var features = EnumSet.of(PlanFeature.OPERATIONAL_DASHBOARD, PlanFeature.PRODUCTION_RECORDS, PlanFeature.QUALITY_INDICATORS);
            if (code != PlanCode.BASIC) features.addAll(EnumSet.of(PlanFeature.LOT_TRACEABILITY,
                    PlanFeature.MAINTENANCE_MANAGEMENT, PlanFeature.ALERTS_AND_RECOMMENDATIONS));
            if (code == PlanCode.ENTERPRISE) features.addAll(EnumSet.of(PlanFeature.ADVANCED_REPORTS,
                    PlanFeature.OPERATIONAL_TRENDS, PlanFeature.SCALABLE_SUPPORT));
            plans.put(code, new SubscriptionPlan(code, configuredPrice == null ? null : configuredPrice.toDomain(), features));
        }
        catalog = Collections.unmodifiableMap(plans);
    }
    public List<SubscriptionPlan> findAll() { return Arrays.stream(PlanCode.values()).map(catalog::get).toList(); }
    public Optional<SubscriptionPlan> findByCode(PlanCode code) { return Optional.ofNullable(catalog.get(code)); }
}

