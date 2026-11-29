package com.molinex.platform.intelligence.domain.model.valueobjects;
public record OperationalReadingId(Long value) {
    public OperationalReadingId { if (value == null || value <= 0) throw new IllegalArgumentException("validation.operational-reading-id.positive"); }
}

