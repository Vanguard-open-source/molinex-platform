package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.BillingPeriod;
import java.math.BigDecimal;
public record PlanPriceResource(BigDecimal amount, String currency, BillingPeriod billingPeriod) {}

