package com.molinex.platform.reporting.domain.model.valueobjects;
import java.time.*;
public record DateRange(LocalDate start, LocalDate end) {
    public DateRange {
        if (start == null || end == null || start.isAfter(end) || end.equals(LocalDate.MAX))
            throw new IllegalArgumentException("validation.reporting-period.order");
    }
    public Instant fromInclusive() { return start.atStartOfDay(ZoneOffset.UTC).toInstant(); }
    public Instant toExclusive() { return end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant(); }
}
