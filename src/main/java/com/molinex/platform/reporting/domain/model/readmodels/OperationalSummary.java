package com.molinex.platform.reporting.domain.model.readmodels;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
public record OperationalSummary(DateRange period, java.util.List<MetricValue> metrics) { public OperationalSummary { metrics=java.util.List.copyOf(metrics); } }
