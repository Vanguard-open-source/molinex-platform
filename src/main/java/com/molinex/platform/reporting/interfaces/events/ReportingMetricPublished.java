package com.molinex.platform.reporting.interfaces.events;

import com.molinex.platform.reporting.domain.model.valueobjects.ReportCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** A metric snapshot published by trusted application code in the mill's transaction. */
public record ReportingMetricPublished(long millId, String sourceContext, long sourceAggregateId,
                                      ReportCategory category, String metricName, BigDecimal value,
                                      String unit, Instant measuredAt, Instant publishedAt,
                                      Map<String, String> dimensions) {
    public ReportingMetricPublished {
        if (millId <= 0 || sourceAggregateId <= 0) {
            throw new IllegalArgumentException("Mill and source IDs must be positive");
        }
        Objects.requireNonNull(sourceContext);
        Objects.requireNonNull(category);
        Objects.requireNonNull(metricName);
        Objects.requireNonNull(value);
        Objects.requireNonNull(unit);
        Objects.requireNonNull(measuredAt);
        Objects.requireNonNull(publishedAt);
        dimensions = Map.copyOf(dimensions);
    }
}
