package com.molinex.platform.quality.domain.model.valueobjects;

public record QualityMeasurement(
        QualityIndicator indicator,
        Percentage value,
        QualityRange expectedRange
) {
    public QualityMeasurement {
        if (indicator == null || value == null || expectedRange == null)
            throw new IllegalArgumentException("validation.quality-measurement.required");
    }

    public boolean isOutsideExpectedRange() {
        return !expectedRange.contains(value);
    }
}
