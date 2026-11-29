package com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalReadingPersistenceEntity;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalReading;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
public final class OperationalReadingPersistenceAssembler {
    private OperationalReadingPersistenceAssembler() {}
    public static OperationalReading toDomain(OperationalReadingPersistenceEntity e) {
        return new OperationalReading(new OperationalReadingId(e.getId()), new MachineId(e.getMachineId()),
                new OperationalMeasurement(new VariableName(e.getVariableName()), new MeasurementValue(e.getMeasurementValue()), new UnitSymbol(e.getUnitSymbol())), e.getRecordedAt());
    }
    public static void copy(OperationalReading d, OperationalReadingPersistenceEntity e) {
        e.setMachineId(d.getMachineId().value()); e.setVariableName(d.getMeasurement().variable().value());
        e.setMeasurementValue(d.getMeasurement().value().value()); e.setUnitSymbol(d.getMeasurement().unit().value());
        e.setRecordedAt(d.getRecordedAt());
    }
}
