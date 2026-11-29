package com.molinex.platform.quality.domain.model.valueobjects;

import java.math.BigDecimal;

public record Percentage(
        BigDecimal value
) {
    public Percentage {
        if (value == null || value.signum() < 0 || value.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Percentage must have at most two decimal places");
        }
    }
}
