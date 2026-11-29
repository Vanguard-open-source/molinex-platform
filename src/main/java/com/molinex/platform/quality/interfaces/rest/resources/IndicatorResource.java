package com.molinex.platform.quality.interfaces.rest.resources;

import java.math.BigDecimal;
import java.time.Instant;


public record IndicatorResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="YIELD_PERCENTAGE") String indicator,
        @io.swagger.v3.oas.annotations.media.Schema(example="85") BigDecimal value,
        @io.swagger.v3.oas.annotations.media.Schema(example="%") String unit,
        boolean available,
        @io.swagger.v3.oas.annotations.media.Schema(example="No measurements available") String reason,
        @io.swagger.v3.oas.annotations.media.Schema(example="QUALITY_ASSESSMENT") String source,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Integer sourceId,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant observedAt
) {
}
