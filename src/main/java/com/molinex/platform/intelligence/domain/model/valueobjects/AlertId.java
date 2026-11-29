package com.molinex.platform.intelligence.domain.model.valueobjects;
public record AlertId(Long value) {
    public AlertId { if (value == null || value <= 0) throw new IllegalArgumentException("validation.alert-id.positive"); }
}

