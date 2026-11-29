package com.molinex.platform.intelligence.domain.model.valueobjects;
public record MachineId(Long value) {
    public MachineId { if (value == null || value <= 0) throw new IllegalArgumentException("validation.machine-id.positive"); }
}

