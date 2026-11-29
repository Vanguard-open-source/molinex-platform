package com.molinex.platform.quality.interfaces.rest.resources;

import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;

import java.math.BigDecimal;
import java.time.Instant;


public record WasteRecordResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Integer id,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal quantityValue,
        MeasurementUnit quantityUnit,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal baseWeightValue,
        MeasurementUnit baseWeightUnit,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal percentage,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant recordedAt
) {
}
