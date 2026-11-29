package com.molinex.platform.quality.domain.model.valueobjects;

import java.time.Instant;

public record IndicatorPeriod(
        Instant from,
        Instant to
) {
    public IndicatorPeriod {
        if (from != null && to != null && from.isAfter(to))
            throw new IllegalArgumentException("validation.indicator-period.order");
    }

    public boolean contains(Instant time) {
        return (from == null || !time.isBefore(from)) && (to == null || !time.isAfter(to));
    }
}
