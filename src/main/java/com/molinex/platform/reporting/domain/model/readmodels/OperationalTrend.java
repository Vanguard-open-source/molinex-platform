package com.molinex.platform.reporting.domain.model.readmodels;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
public record OperationalTrend(MetricName indicator, DateRange period, String unit, java.util.List<TrendPoint> points) { public OperationalTrend { points=java.util.List.copyOf(points); } }
