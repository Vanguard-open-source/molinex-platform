package com.molinex.platform.intelligence.domain.model.aggregates;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.model.events.OperationalAnomalyDetected;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import java.time.Instant;
import lombok.Getter;
@Getter
public class OperationalAnomaly extends AbstractDomainAggregateRoot<OperationalAnomaly> {
    private OperationalAnomalyId id;
    private final OperationalReadingId readingId;
    private final OperationalMeasurement measurement;
    private final EvaluationRule rule;
    private final Instant detectedAt;
    private AnomalyStatus status;
    public OperationalAnomaly(OperationalAnomalyId id, OperationalReadingId readingId, OperationalMeasurement measurement,
                              EvaluationRule rule, Instant detectedAt, AnomalyStatus status) {
        this.id = id;
        if (readingId == null) throw new IllegalArgumentException("validation.operational-anomaly.reading-id.required"); this.readingId = readingId;
        if (measurement == null) throw new IllegalArgumentException("validation.operational-anomaly.measurement.required"); this.measurement = measurement;
        if (rule == null) throw new IllegalArgumentException("validation.operational-anomaly.rule.required"); this.rule = rule;
        if (detectedAt == null) throw new IllegalArgumentException("validation.operational-anomaly.detected-at.required"); this.detectedAt = detectedAt;
        if (status == null) throw new IllegalArgumentException("validation.operational-anomaly.status.required"); this.status = status;
        if (!rule.criterion().isViolatedBy(measurement.value()))
            throw new IllegalArgumentException("validation.operational-anomaly.reading.out-of-range");
    }
    public void assignId(OperationalAnomalyId id) {
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }
    public void acknowledge() {
        if (status == AnomalyStatus.RESOLVED) throw new IllegalStateException("validation.operational-anomaly.acknowledge.resolved");
        if (status == AnomalyStatus.ACKNOWLEDGED) return;
        status = AnomalyStatus.ACKNOWLEDGED; registerDomainEvent(new com.molinex.platform.intelligence.domain.model.events.OperationalAnomalyStatusChanged(id.value()));
    }
    public void resolve() {
        if (status == AnomalyStatus.DETECTED) throw new IllegalStateException("validation.operational-anomaly.resolve.unacknowledged");
        if (status == AnomalyStatus.RESOLVED) return;
        status = AnomalyStatus.RESOLVED; registerDomainEvent(new com.molinex.platform.intelligence.domain.model.events.OperationalAnomalyStatusChanged(id.value()));
    }
    public void onCreated() { registerDomainEvent(new OperationalAnomalyDetected(id.value())); }
}

