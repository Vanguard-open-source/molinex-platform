package com.molinex.platform.quality.interfaces.rest.resources;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record RecordQualityResultsResource(
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        @NotNull(message = "{validation.not-null}")
        @Valid
        List<
                @NotNull(message = "{validation.not-null}")
                @Valid
                        QualityMeasurementResource> measurements,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant assessedAt
) {
}
