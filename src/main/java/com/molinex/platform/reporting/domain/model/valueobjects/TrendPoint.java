package com.molinex.platform.reporting.domain.model.valueobjects;
import java.math.BigDecimal;
import java.time.Instant;
public record TrendPoint(Instant recordedAt, BigDecimal value) {}
