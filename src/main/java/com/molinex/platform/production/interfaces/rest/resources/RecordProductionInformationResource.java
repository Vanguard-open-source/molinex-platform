package com.molinex.platform.production.interfaces.rest.resources;

import jakarta.validation.constraints.*;
import com.molinex.platform.production.domain.model.valueobjects.ProductionStatus;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;

import java.math.BigDecimal;
import java.time.Instant;

public record RecordProductionInformationResource(
        @NotNull(message = "{validation.not-null}") @Positive(message = "{validation.positive}") @io.swagger.v3.oas.annotations.media.Schema(example="1") Long batchId, @NotBlank(message = "{validation.not-blank}") @Size(max = 120, message = "{validation.size}") @io.swagger.v3.oas.annotations.media.Schema(example="Husking") String processName, @NotNull(message = "{validation.not-null}") @Positive(message = "{validation.positive}") @Digits(integer = 14, fraction = 4, message = "{validation.digits}") @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal processedWeightValue, @NotNull(message = "{validation.not-null}") MeasurementUnit processedWeightUnit,
        @NotNull(message = "{validation.not-null}") @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant startedAt, @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant finishedAt, @NotNull(message = "{validation.not-null}") ProductionStatus status, @NotNull(message = "{validation.not-null}") @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant recordedAt
) {
}
