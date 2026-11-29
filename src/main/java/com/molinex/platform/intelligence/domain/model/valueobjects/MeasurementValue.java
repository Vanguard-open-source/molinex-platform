package com.molinex.platform.intelligence.domain.model.valueobjects;
import java.math.BigDecimal;
public record MeasurementValue(BigDecimal value) {
    public MeasurementValue {
        if (value == null || Math.max(value.scale(), 0) > 4 || value.precision() - value.scale() > 14)
            throw new IllegalArgumentException("validation.measurement-value.precision");
    }
}

