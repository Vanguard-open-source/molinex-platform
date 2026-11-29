package com.molinex.platform.reporting.domain.model.valueobjects;
import java.math.BigDecimal;
import java.time.Instant;
public record MetricValue(MetricName name, BigDecimal value, String unit, Instant measuredAt) {
    public MetricValue { if (name == null) throw new IllegalArgumentException("validation.metric-value.name.required"); if (value == null) throw new IllegalArgumentException("validation.metric-value.value.required"); if (unit == null) throw new IllegalArgumentException("validation.metric-value.unit.required"); if (measuredAt == null) throw new IllegalArgumentException("validation.metric-value.measured-at.required"); }
}
