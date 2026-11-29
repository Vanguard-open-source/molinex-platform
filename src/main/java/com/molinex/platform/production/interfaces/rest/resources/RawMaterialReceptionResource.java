package com.molinex.platform.production.interfaces.rest.resources;

import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;

import java.math.BigDecimal;
import java.time.Instant;

public record RawMaterialReceptionResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long id,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant receivedAt,
        @io.swagger.v3.oas.annotations.media.Schema(example="Agro Norte") String supplierName,
        @io.swagger.v3.oas.annotations.media.Schema(example="Piura") String originDescription,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal quantityValue,
        MeasurementUnit quantityUnit
) {
}
