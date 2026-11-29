package com.molinex.platform.quality.interfaces.rest.resources;

import com.molinex.platform.quality.domain.model.valueobjects.QualityIndicator;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record QualityMeasurementResource(
        @NotNull(message = "{validation.not-null}")
        QualityIndicator indicator,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal value,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="70") BigDecimal expectedMinimum,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="100") BigDecimal expectedMaximum
) {
}
