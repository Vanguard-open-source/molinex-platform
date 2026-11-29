package com.molinex.platform.quality.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;


public record IndicatorSetResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant from,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant to,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        List<IndicatorResource> indicators
) {
}
