package com.molinex.platform.production.interfaces.rest.resources;

import com.molinex.platform.production.domain.model.valueobjects.ProductionStatus;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductionRecordResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long id, @io.swagger.v3.oas.annotations.media.Schema(example="1") Long batchId, @io.swagger.v3.oas.annotations.media.Schema(example="Husking") String processName, @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal processedWeightValue, MeasurementUnit processedWeightUnit,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant startedAt, @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant finishedAt, ProductionStatus status, @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant recordedAt
) {
}
