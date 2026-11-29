package com.molinex.platform.commercial.interfaces.rest.transform;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.interfaces.rest.resources.*;
import java.util.*;

public final class SubscriptionPlanResourceAssembler {
    private SubscriptionPlanResourceAssembler() {}
    public static SubscriptionPlanResource toResource(SubscriptionPlan plan, Locale locale) {
        var prefix = switch (plan.code()) {
            case BASIC -> "plan.basic";
            case PROFESSIONAL -> "plan.professional";
            case ENTERPRISE -> "plan.enterprise";
        };
        return new SubscriptionPlanResource(plan.code(), message(prefix + ".name", locale),
                message(prefix + ".description", locale), plan.price().map(SubscriptionPlanResourceAssembler::price).orElse(null),
                plan.price().isEmpty(), plan.price().isEmpty() ? message("plan.quotation", locale) : null,
                features(plan.features(), locale));
    }
    public static PlanPriceResource price(PlanPrice price) {
        return new PlanPriceResource(price.amount(), price.currency(), price.billingPeriod());
    }
    public static List<PlanFeatureResource> features(Set<PlanFeature> included, Locale locale) {
        return Arrays.stream(PlanFeature.values()).map(feature -> new PlanFeatureResource(feature,
                message(featureKey(feature), locale), included.contains(feature))).toList();
    }
    private static String featureKey(PlanFeature feature) {
        return switch (feature) {
            case OPERATIONAL_DASHBOARD -> "plan.feature.operational-dashboard";
            case PRODUCTION_RECORDS -> "plan.feature.production-records";
            case QUALITY_INDICATORS -> "plan.feature.quality-indicators";
            case LOT_TRACEABILITY -> "plan.feature.lot-traceability";
            case MAINTENANCE_MANAGEMENT -> "plan.feature.maintenance-management";
            case ALERTS_AND_RECOMMENDATIONS -> "plan.feature.alerts-and-recommendations";
            case ADVANCED_REPORTS -> "plan.feature.advanced-reports";
            case OPERATIONAL_TRENDS -> "plan.feature.operational-trends";
            case SCALABLE_SUPPORT -> "plan.feature.scalable-support";
        };
    }
    private static String message(String key, Locale locale) {
        return ResourceBundle.getBundle("messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)).getString(key);
    }
}

