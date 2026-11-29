package com.molinex.platform.intelligence.domain.model.valueobjects;
public record OperationalAnomalyId(Long value) {
    public OperationalAnomalyId { if (value == null || value <= 0) throw new IllegalArgumentException("validation.operational-anomaly-id.positive"); }
}

