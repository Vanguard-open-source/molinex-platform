package com.molinex.platform.quality.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;


public record QualityAssessmentResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Integer id,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long productionRecordId,
        List<QualityMeasurementResource> measurements,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant assessedAt
) {
}
