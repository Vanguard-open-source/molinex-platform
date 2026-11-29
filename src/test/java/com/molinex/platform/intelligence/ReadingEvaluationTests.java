package com.molinex.platform.intelligence;

import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.events.OperationalReadingRecorded;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.services.AnomalyDetectionService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class ReadingEvaluationTests {
    private EvaluationRule rule() {
        return new EvaluationRule(new EvaluationCriterion(new MeasurementValue(BigDecimal.ZERO),
                new MeasurementValue(new BigDecimal("80"))), AlertPriority.HIGH,
                "DEMO: inspect cooling; illustrative criterion only", true);
    }
    private OperationalReading reading(String value) {
        return new OperationalReading(new OperationalReadingId(1L), new MachineId(1L),
                new OperationalMeasurement(new VariableName("temperature"),
                        new MeasurementValue(new BigDecimal(value)), new UnitSymbol("C")), Instant.now());
    }

    @Test void thresholdsAreInclusive() {
        var detection = new AnomalyDetectionService();
        for (var value : new String[]{"0", "40", "80"})
            assertTrue(detection.detect(reading(value), rule()).isEmpty(), value);
        for (var value : new String[]{"-0.0001", "80.0001"}) {
            var anomaly = detection.detect(reading(value), rule()).orElseThrow();
            assertEquals(AnomalyStatus.DETECTED, anomaly.getStatus());
            assertEquals(new OperationalReadingId(1L), anomaly.getReadingId());
            assertEquals(rule().recommendation(), anomaly.getRule().recommendation());
        }
    }

    @Test void invertedBoundsAndUnsupportedPrecisionAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluationCriterion(
                new MeasurementValue(BigDecimal.TEN), new MeasurementValue(BigDecimal.ONE)));
        assertThrows(IllegalArgumentException.class, () -> reading("80.00001"));
        assertThrows(IllegalArgumentException.class, () -> reading("100000000000000"));
        assertDoesNotThrow(() -> reading("99999999999999.9999"));
    }

    @Test void readingRecordsItsAssignedIdentityInTheDomainEvent() {
        var reading = reading("40");
        reading.onCreated();
        assertEquals(new OperationalReadingRecorded(1L), reading.domainEvents().iterator().next());
        assertThrows(IllegalArgumentException.class, () -> reading.assignId(new OperationalReadingId(2L)));
        assertThrows(IllegalArgumentException.class, () -> reading.assignId(null));
    }

    @Test void normalMeasurementCannotBeReconstitutedAsAnAnomaly() {
        assertThrows(IllegalArgumentException.class, () -> new OperationalAnomaly(null,
                new OperationalReadingId(1L), reading("40").getMeasurement(), rule(),
                Instant.now(), AnomalyStatus.DETECTED));
    }
}
