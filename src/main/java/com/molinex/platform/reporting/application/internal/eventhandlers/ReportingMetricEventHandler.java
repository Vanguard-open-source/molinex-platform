package com.molinex.platform.reporting.application.internal.eventhandlers;

import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.valueobjects.MetricName;
import com.molinex.platform.reporting.domain.model.valueobjects.MetricValue;
import com.molinex.platform.reporting.domain.repositories.ReportingProjectionRepository;
import com.molinex.platform.reporting.interfaces.events.ReportingMetricPublished;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class ReportingMetricEventHandler {
    private final CurrentMillProvider currentMill;
    private final ReportingProjectionRepository projections;

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(ReportingMetricPublished event) {
        if (currentMill.requireMillId() != event.millId()) {
            throw new IllegalArgumentException("Reporting event belongs to a different mill");
        }

        var value = new MetricValue(new MetricName(event.metricName()), event.value(),
                event.unit(), event.measuredAt());
        projections.upsert(new MetricProjection(null, event.sourceContext(), event.sourceAggregateId(),
                event.category(), value, event.publishedAt(), event.dimensions()));
    }
}
