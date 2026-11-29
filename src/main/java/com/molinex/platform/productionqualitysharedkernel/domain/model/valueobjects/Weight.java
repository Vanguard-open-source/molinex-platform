package com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects;

import java.math.BigDecimal;

public record Weight(BigDecimal value, MeasurementUnit unit) {

    public Weight {
        if (value == null || unit == null) {
            throw new IllegalArgumentException("validation.weight.required");
        }
        var normalized = value.stripTrailingZeros();
        if (normalized.scale() > 4 || (long) normalized.precision() - normalized.scale() > 14) {
            throw new IllegalArgumentException("validation.weight.precision");
        }
    }

    public boolean isPositive() {
        return value.signum() > 0;
    }

    public boolean isNonNegative() {
        return value.signum() >= 0;
    }

    public BigDecimal inKilograms() {
        return unit == MeasurementUnit.METRIC_TON ? value.movePointRight(3) : value;
    }
}
