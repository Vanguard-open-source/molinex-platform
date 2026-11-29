package com.molinex.platform.production.interfaces.rest.resources;

import jakarta.validation.constraints.*;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.MeasurementUnit;

import java.math.BigDecimal;
import java.time.Instant;

public record RecordRawMaterialReceptionResource(
        @NotNull(message = "{validation.not-null}") @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant receivedAt,
        @NotBlank(message = "{validation.not-blank}") @Size(max = 150, message = "{validation.size}") @io.swagger.v3.oas.annotations.media.Schema(example="Agro Norte") String supplierName,
        @NotBlank(message = "{validation.not-blank}") @Size(max = 255, message = "{validation.size}") @io.swagger.v3.oas.annotations.media.Schema(example="Piura") String originDescription,
        @NotNull(message = "{validation.not-null}") @Positive(message = "{validation.positive}") @Digits(integer = 14, fraction = 4, message = "{validation.digits}") @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal quantityValue,
        @NotNull(message = "{validation.not-null}") MeasurementUnit quantityUnit
) {
}
