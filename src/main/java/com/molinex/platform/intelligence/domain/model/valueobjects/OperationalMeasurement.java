package com.molinex.platform.intelligence.domain.model.valueobjects;
public record OperationalMeasurement(VariableName variable, MeasurementValue value, UnitSymbol unit) {
    public OperationalMeasurement { if (variable == null) throw new IllegalArgumentException("validation.operational-measurement.variable.required"); if (value == null) throw new IllegalArgumentException("validation.operational-measurement.value.required"); if (unit == null) throw new IllegalArgumentException("validation.operational-measurement.unit.required"); }
}

