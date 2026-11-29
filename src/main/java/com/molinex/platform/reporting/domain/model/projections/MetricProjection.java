package com.molinex.platform.reporting.domain.model.projections;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
import java.time.Instant;
import java.util.*;
/** A read projection owned by Reporting; deliberately not an aggregate root. */
public record MetricProjection(Long id, String sourceContext, Long sourceAggregateId, ReportCategory category,
        MetricValue metric, Instant lastEventAt, Map<String,String> dimensions) {
    public MetricProjection { dimensions=Map.copyOf(dimensions); }
}
