package com.molinex.platform.reporting.application.internal.projectionservices;
import com.molinex.platform.reporting.application.projectionservices.ReportingProjectionService;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
import com.molinex.platform.reporting.domain.repositories.ReportingProjectionRepository;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
@Service @RequiredArgsConstructor
public class ReportingProjectionServiceImpl implements ReportingProjectionService {
    private final ReportingProjectionRepository projections;
    private final CurrentMillProvider currentMill;
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void handle(PublishedMetricEvent event) {
        if (currentMill.requireMillId() != event.millId())
            throw new IllegalArgumentException("validation.mill.event-scope.invalid");
        projections.upsert(new MetricProjection(null, event.sourceContext(), event.sourceAggregateId(),
                ReportCategory.valueOf(event.category()), new MetricValue(new MetricName(event.metricName()),
                event.metricValue(), event.unit(), event.measuredAt()), event.publishedAt(), event.dimensions()));
    }
}
