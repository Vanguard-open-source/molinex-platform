package com.molinex.platform.reporting.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.reporting.infrastructure.persistence.jpa.entities.MetricProjectionPersistenceEntity;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
import java.util.HashMap;
public final class MetricProjectionPersistenceAssembler {
    private MetricProjectionPersistenceAssembler() {}
    public static MetricProjection toDomain(MetricProjectionPersistenceEntity e) {
        return new MetricProjection(e.getId(),e.getSourceContext(),e.getSourceAggregateId(),e.getCategory(),
                new MetricValue(new MetricName(e.getMetricName()),e.getMetricValue(),e.getUnit(),e.getMeasuredAt()),e.getLastEventAt(),e.getDimensions());
    }
    public static void copy(MetricProjection p,MetricProjectionPersistenceEntity e) {
        e.setSourceContext(p.sourceContext());e.setSourceAggregateId(p.sourceAggregateId());e.setCategory(p.category());
        e.setMetricName(p.metric().name().value());e.setMetricValue(p.metric().value());e.setUnit(p.metric().unit());
        e.setMeasuredAt(p.metric().measuredAt());e.setLastEventAt(p.lastEventAt());e.setDimensions(new HashMap<>(p.dimensions()));
    }
}
