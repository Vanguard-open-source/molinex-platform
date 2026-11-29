package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import java.util.List;
public record SubscriptionPlanResource(PlanCode code, String name, String description, PlanPriceResource price,
                                       boolean quotationRequired, String quotationMessage, List<PlanFeatureResource> features) {}

