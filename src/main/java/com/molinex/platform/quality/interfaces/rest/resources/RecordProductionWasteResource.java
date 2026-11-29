package com.molinex.platform.quality.interfaces.rest.resources;

import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record RecordProductionWasteResource(
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal quantityValue,
        @NotNull(message = "{validation.not-null}")
        MeasurementUnit quantityUnit,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal baseWeightValue,
        MeasurementUnit baseWeightUnit,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant recordedAt
) {
}
