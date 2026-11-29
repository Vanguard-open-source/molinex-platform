package com.molinex.platform.intelligence.interfaces.rest.resources;
import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
@Schema(example = "{\"machineId\":1,\"variableName\":\"temperature\",\"value\":85.5,\"unitSymbol\":\"C\",\"recordedAt\":\"2026-11-27T10:00:00Z\"}")
public record SensorReadingResource(
    @NotNull(message = "{validation.not-null}") @Positive(message = "{validation.positive}") Long machineId,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 100, message = "{validation.size}") String variableName,
    @NotNull(message = "{validation.not-null}") @Digits(integer = 14, fraction = 4, message = "{validation.digits}") BigDecimal value,
    @NotBlank(message = "{validation.not-blank}") @Size(max = 30, message = "{validation.size}") String unitSymbol,
    @NotNull(message = "{validation.not-null}") Instant recordedAt) {}
