package com.molinex.platform.intelligence.interfaces.rest.resources;
import java.math.BigDecimal;
import java.time.Instant;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
public record OperationalAnomalyResource(Long id, Long readingId, String variableName, BigDecimal measuredValue,
    String unitSymbol, BigDecimal minimumValue, BigDecimal maximumValue, Instant detectedAt,
    AnomalyStatus status, AlertPriority priority, String recommendation) {}
