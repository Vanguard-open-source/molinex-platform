package com.molinex.platform.reporting.domain.model.valueobjects;
public record MetricName(String value) {
    public MetricName { if (value == null || value.isBlank() || value.length() > 100) throw new IllegalArgumentException("validation.metric-name.invalid"); }
}
