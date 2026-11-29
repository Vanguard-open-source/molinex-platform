package com.molinex.platform.quality.interfaces.rest.resources;

import java.util.List;


public record RiceCompositionResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long batchId,
        boolean available,
        @io.swagger.v3.oas.annotations.media.Schema(example="No measurements available") String reason,
        List<QualityAssessmentResource> assessments
) {
}
