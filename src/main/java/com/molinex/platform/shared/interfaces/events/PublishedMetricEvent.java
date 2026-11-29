package com.molinex.platform.shared.interfaces.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** Versioned published language; contains scalar snapshots, never producer domain objects. */
public record PublishedMetricEvent(
        String sourceContext, Long sourceAggregateId, String category, String metricName,
        BigDecimal metricValue, String unit, Instant measuredAt, Instant publishedAt,
        int payloadVersion, Map<String, String> dimensions, Long millId) {
    public PublishedMetricEvent {
        Objects.requireNonNull(sourceContext);
        Objects.requireNonNull(sourceAggregateId);
        Objects.requireNonNull(category);
        Objects.requireNonNull(metricName);
        Objects.requireNonNull(metricValue);
        Objects.requireNonNull(unit);
        Objects.requireNonNull(measuredAt);
        Objects.requireNonNull(publishedAt);
        dimensions = Map.copyOf(dimensions);
        if (sourceAggregateId <= 0 || payloadVersion != 2 || millId == null || millId <= 0) throw new IllegalArgumentException("validation.published-metric.invalid");
    }
}

