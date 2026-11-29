package com.molinex.platform.commercial.domain.model.valueobjects;
import java.time.Instant;
public record SubscriptionPeriod(Instant start, Instant end) {
    public SubscriptionPeriod {
        if (start == null || end == null || !end.isAfter(start))
            throw new IllegalArgumentException("validation.subscription.period.valid");
    }
    public boolean contains(Instant time) { return time != null && !time.isBefore(start) && time.isBefore(end); }
}

