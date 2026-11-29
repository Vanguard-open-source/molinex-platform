package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanFeature;
public record PlanFeatureResource(PlanFeature code, String label, boolean included) {}

