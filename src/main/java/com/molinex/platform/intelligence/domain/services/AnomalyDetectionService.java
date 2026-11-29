package com.molinex.platform.intelligence.domain.services;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import java.time.Instant;
import java.util.Optional;
public final class AnomalyDetectionService {
    public Optional<OperationalAnomaly> detect(OperationalReading reading, EvaluationRule rule) {
        if (!rule.criterion().isViolatedBy(reading.getMeasurement().value())) return Optional.empty();
        return Optional.of(new OperationalAnomaly(null, reading.getId(), reading.getMeasurement(), rule, Instant.now(), AnomalyStatus.DETECTED));
    }
}

