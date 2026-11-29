package com.molinex.platform.quality.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.RequestHeader;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import com.molinex.platform.quality.application.queryservices.YieldIndicatorQueryService;
import com.molinex.platform.quality.domain.model.queries.GetYieldIndicatorsQuery;
import com.molinex.platform.quality.interfaces.rest.resources.IndicatorSetResource;
import com.molinex.platform.quality.interfaces.rest.transform.IndicatorResourceFromValueAssembler;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping(value="/api/v1/yield-indicators", produces=org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMINISTRATOR') and @qualitySubscriptionAccess.qualityIndicators()")
public class YieldIndicatorsController {
    private final YieldIndicatorQueryService queries;

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Recorded indicators and their availability",
            content = @Content(schema = @Schema(implementation = IndicatorSetResource.class)))
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @Operation(summary = "Recorded quality and calculated waste indicators with explicit availability")
    public IndicatorSetResource get(
            @RequestParam(required = false)
            Instant from,
            @RequestParam(required = false)
            Instant to,
            @RequestParam(required = false)
            Long productionRecordId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return new IndicatorSetResource(from, to, productionRecordId,
                queries.handle(new GetYieldIndicatorsQuery(from, to, productionRecordId)).stream()
                        .map(IndicatorResourceFromValueAssembler::toResourceFromValue).toList());
    }
}
