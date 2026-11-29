package com.molinex.platform.quality.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.RequestHeader;

import com.molinex.platform.quality.application.queryservices.RiceCompositionQueryService;
import com.molinex.platform.quality.domain.model.queries.GetRiceCompositionQuery;
import com.molinex.platform.quality.interfaces.rest.resources.RiceCompositionResource;
import com.molinex.platform.quality.interfaces.rest.transform.QualityAssessmentResourceFromEntityAssembler;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value="/api/v1/rice-composition", produces=org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'OPERATOR') and @qualitySubscriptionAccess.qualityIndicators()")
public class RiceCompositionController {
    private final RiceCompositionQueryService queries;

    @GetMapping
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "404", description = "Referenced resource does not exist",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Referenced resource does not exist\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @Operation(summary = "Recorded rice composition for one batch; no averaging")
    @ApiResponse(responseCode = "200", description = "Composition availability and observations",
            content = @Content(schema = @Schema(implementation = RiceCompositionResource.class)))
    public ResponseEntity<?> get(
            @RequestParam
            Long batchId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(queries.handle(new GetRiceCompositionQuery(batchId)),
                values -> new RiceCompositionResource(batchId, !values.isEmpty(),
                        values.isEmpty() ? "No quality results for this batch" : null,
                        values.stream().map(QualityAssessmentResourceFromEntityAssembler::toResourceFromEntity)
                                .toList()), HttpStatus.OK);
    }
}
