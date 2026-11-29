package com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalAnomalyPersistenceEntity;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalAnomaly;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
public final class OperationalAnomalyPersistenceAssembler {
    private OperationalAnomalyPersistenceAssembler() {}
    public static OperationalAnomaly toDomain(OperationalAnomalyPersistenceEntity e) {
        var reading = OperationalReadingPersistenceAssembler.toDomain(e.getReading());
        var rule = new EvaluationRule(new EvaluationCriterion(new MeasurementValue(e.getMinimumValue()), new MeasurementValue(e.getMaximumValue())),
                e.getPriority(), e.getRecommendation(), e.isAttentionRequired());
        return new OperationalAnomaly(new OperationalAnomalyId(e.getId()), reading.getId(), reading.getMeasurement(), rule, e.getDetectedAt(), e.getStatus());
    }
    public static void copy(OperationalAnomaly d, OperationalAnomalyPersistenceEntity e) {
        e.setMinimumValue(d.getRule().criterion().minimum().value()); e.setMaximumValue(d.getRule().criterion().maximum().value());
        e.setDetectedAt(d.getDetectedAt()); e.setStatus(d.getStatus()); e.setPriority(d.getRule().priority());
        e.setRecommendation(d.getRule().recommendation()); e.setAttentionRequired(d.getRule().attentionRequired());
    }
}
