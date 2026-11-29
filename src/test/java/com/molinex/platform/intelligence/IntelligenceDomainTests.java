package com.molinex.platform.intelligence;

import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.services.AnomalyDetectionService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IntelligenceDomainTests {
    private EvaluationRule rule() {
        return new EvaluationRule(new EvaluationCriterion(new MeasurementValue(BigDecimal.ZERO),
                new MeasurementValue(new BigDecimal("80"))),AlertPriority.HIGH,"Inspect cooling and lubrication",true);
    }
    private OperationalReading reading(String value) {
        return new OperationalReading(new OperationalReadingId(1L),new MachineId(1L),
                new OperationalMeasurement(new VariableName("temperature"),new MeasurementValue(new BigDecimal(value)),new UnitSymbol("C")),Instant.now());
    }
    @Test void thresholdsAreInclusiveAndOnlyOutOfRangeReadingsCreateAnomalies() {
        var detector=new AnomalyDetectionService();
        assertTrue(detector.detect(reading("0"),rule()).isEmpty());
        assertTrue(detector.detect(reading("80"),rule()).isEmpty());
        assertTrue(detector.detect(reading("80.0001"),rule()).isPresent());
        assertTrue(detector.detect(reading("-0.0001"),rule()).isPresent());
    }
    @Test void invertedBoundsAndOverPreciseMeasurementsAreRejected() {
        assertThrows(IllegalArgumentException.class,()->new EvaluationCriterion(new MeasurementValue(BigDecimal.TEN),new MeasurementValue(BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class,()->reading("80.00001"));
    }
    @Test void anomalyCannotSkipAcknowledgementAndCannotBeReopenedAfterResolution() {
        var anomaly=new AnomalyDetectionService().detect(reading("85"),rule()).orElseThrow();
        assertThrows(IllegalStateException.class,anomaly::resolve);
        anomaly.assignId(new OperationalAnomalyId(1L));
        anomaly.acknowledge();anomaly.resolve();
        assertEquals(AnomalyStatus.RESOLVED,anomaly.getStatus());
        assertThrows(IllegalStateException.class,anomaly::acknowledge);
    }
    @Test void closedAlertsCannotBeAcknowledgedAgain() {
        var alert=new Alert(new AlertId(1L),new OperationalAnomalyId(1L),AlertPriority.HIGH,Instant.now(),AlertStatus.OPEN);
        assertThrows(IllegalStateException.class,()->alert.attend(AlertAction.CLOSE));
        alert.attend(AlertAction.ACKNOWLEDGE);alert.attend(AlertAction.CLOSE);
        assertEquals(AlertStatus.CLOSED,alert.getStatus());
        assertThrows(IllegalStateException.class,()->alert.attend(AlertAction.ACKNOWLEDGE));
    }
}
