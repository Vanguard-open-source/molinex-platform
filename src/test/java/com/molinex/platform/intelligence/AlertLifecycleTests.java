package com.molinex.platform.intelligence;

import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.services.AnomalyDetectionService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class AlertLifecycleTests {
    private Alert alert() {
        return new Alert(new AlertId(7L), new OperationalAnomalyId(3L), AlertPriority.HIGH,
                Instant.parse("2026-11-28T12:00:00Z"), AlertStatus.OPEN);
    }
    private OperationalAnomaly anomaly() {
        var reading = new OperationalReading(new OperationalReadingId(1L), new MachineId(1L),
                new OperationalMeasurement(new VariableName("temperature"), new MeasurementValue(new BigDecimal("85")),
                        new UnitSymbol("C")), Instant.now());
        var rule = new EvaluationRule(new EvaluationCriterion(new MeasurementValue(BigDecimal.ZERO),
                new MeasurementValue(new BigDecimal("80"))), AlertPriority.HIGH, "DEMO: inspect cooling", true);
        var anomaly = new AnomalyDetectionService().detect(reading, rule).orElseThrow();
        anomaly.assignId(new OperationalAnomalyId(3L));
        return anomaly;
    }

    @Test void alertMustBeAcknowledgedBeforeClosingAndCannotReopen() {
        var alert = alert();
        assertThrows(IllegalStateException.class, () -> alert.attend(AlertAction.CLOSE));
        assertEquals(AlertStatus.OPEN, alert.getStatus());
        alert.attend(AlertAction.ACKNOWLEDGE);
        alert.attend(AlertAction.CLOSE);
        assertEquals(AlertStatus.CLOSED, alert.getStatus());
        assertThrows(IllegalStateException.class, () -> alert.attend(AlertAction.ACKNOWLEDGE));
        assertEquals(AlertPriority.HIGH, alert.getPriority());
    }

    @Test void repeatedAlertActionsDoNotPublishDuplicateTransitionEvents() {
        var alert = alert();
        alert.attend(AlertAction.ACKNOWLEDGE);
        alert.attend(AlertAction.ACKNOWLEDGE);
        assertEquals(1, alert.domainEvents().size());
        alert.attend(AlertAction.CLOSE);
        alert.attend(AlertAction.CLOSE);
        assertEquals(2, alert.domainEvents().size());
    }

    @Test void anomalyLifecyclePreservesRecommendationAndRejectsReopening() {
        var anomaly = anomaly();
        var recommendation = anomaly.getRule().recommendation();
        assertThrows(IllegalStateException.class, anomaly::resolve);
        anomaly.acknowledge();
        anomaly.acknowledge();
        anomaly.resolve();
        anomaly.resolve();
        assertEquals(2, anomaly.domainEvents().size());
        assertEquals(AnomalyStatus.RESOLVED, anomaly.getStatus());
        assertEquals(recommendation, anomaly.getRule().recommendation());
        assertThrows(IllegalStateException.class, anomaly::acknowledge);
    }
}
