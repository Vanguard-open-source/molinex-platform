package com.molinex.platform.commercial.interfaces.rest.resources;
import java.util.List;
/** Plan benefits for the selected mill; account role permissions remain a separate condition. */
public record SubscriptionAccessResource(boolean active,List<PlanFeatureResource> features) {}
