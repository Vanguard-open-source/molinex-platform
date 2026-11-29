package com.molinex.platform.intelligence.domain.model.aggregates;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.model.events.OperationalReadingRecorded;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import java.time.Instant;
import lombok.Getter;
@Getter
public class OperationalReading extends AbstractDomainAggregateRoot<OperationalReading> {
    private OperationalReadingId id;
    private final MachineId machineId;
    private final OperationalMeasurement measurement;
    private final Instant recordedAt;
    public OperationalReading(OperationalReadingId id, MachineId machineId, OperationalMeasurement measurement, Instant recordedAt) {
        this.id = id;
        if (machineId == null) throw new IllegalArgumentException("validation.operational-reading.machine-id.required"); this.machineId = machineId;
        if (measurement == null) throw new IllegalArgumentException("validation.operational-reading.measurement.required"); this.measurement = measurement;
        if (recordedAt == null) throw new IllegalArgumentException("validation.recorded-at.required");
        this.recordedAt = recordedAt;
    }
    public void assignId(OperationalReadingId id) {
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }
    public void onCreated() { registerDomainEvent(new OperationalReadingRecorded(id.value())); }
}

