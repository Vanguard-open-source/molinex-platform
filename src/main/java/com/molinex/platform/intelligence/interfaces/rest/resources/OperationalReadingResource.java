package com.molinex.platform.intelligence.interfaces.rest.resources;
import java.math.BigDecimal;
import java.time.Instant;
import io.swagger.v3.oas.annotations.media.Schema;
public record OperationalReadingResource(
    @Schema(example="1") Long id, @Schema(example="1") Long machineId,
    @Schema(example="temperature") String variableName, @Schema(example="85.5") BigDecimal value,
    @Schema(example="C") String unitSymbol, Instant recordedAt) {}
