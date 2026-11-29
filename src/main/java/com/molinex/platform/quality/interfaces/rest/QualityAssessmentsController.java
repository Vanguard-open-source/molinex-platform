package com.molinex.platform.quality.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;

import com.molinex.platform.quality.application.commandservices.QualityAssessmentCommandService;
import com.molinex.platform.quality.application.queryservices.QualityAssessmentQueryService;
import com.molinex.platform.quality.domain.model.queries.GetAllQualityResultsQuery;
import com.molinex.platform.quality.domain.model.queries.GetQualityAssessmentByIdQuery;
import com.molinex.platform.quality.interfaces.rest.resources.QualityAssessmentResource;
import com.molinex.platform.quality.interfaces.rest.resources.RecordQualityResultsResource;
import com.molinex.platform.quality.interfaces.rest.transform.QualityAssessmentResourceFromEntityAssembler;
import com.molinex.platform.quality.interfaces.rest.transform.RecordQualityResultsCommandFromResourceAssembler;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/v1/quality-results", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "QualityAssessment")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'OPERATOR') and @qualitySubscriptionAccess.qualityIndicators()")
public class QualityAssessmentsController {
    private final QualityAssessmentCommandService commands;

    @PostMapping("")
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "404", description = "Referenced resource does not exist",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Referenced resource does not exist\"}")))
    @ApiResponse(responseCode = "409", description = "Conflicting stored data or duplicate identifier",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/conflict\",\"title\":\"Conflict\",\"status\":409,\"detail\":\"Conflicting stored data or duplicate identifier\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @Operation(summary = "RecordQualityResults")
    @ApiResponse(responseCode = "201", description = "Resource persisted",
            content = @Content(schema = @Schema(implementation = QualityAssessmentResource.class)))
    public ResponseEntity<?> create(
            @Valid
            @RequestBody
            RecordQualityResultsResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(RecordQualityResultsCommandFromResourceAssembler.toCommandFromResource(resource)),
                QualityAssessmentResourceFromEntityAssembler::toResourceFromEntity, HttpStatus.valueOf(201));
    }

    private final QualityAssessmentQueryService queries;

    @GetMapping
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @Operation(summary = "List quality-results")
    @ApiResponse(responseCode = "200", description = "Resource collection", content = @Content(
            array = @ArraySchema(schema = @Schema(implementation = QualityAssessmentResource.class))))
    public ResponseEntity<List<QualityAssessmentResource>> getAll(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetAllQualityResultsQuery()).stream()
                .map(QualityAssessmentResourceFromEntityAssembler::toResourceFromEntity).toList());
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "404", description = "Referenced resource does not exist",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Referenced resource does not exist\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @Operation(summary = "Find QualityAssessment by identifier")
    @ApiResponse(responseCode = "200", description = "Resource found",
            content = @Content(schema = @Schema(implementation = QualityAssessmentResource.class)))
    public ResponseEntity<?> getById(
            @PathVariable
            Integer id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetQualityAssessmentByIdQuery(id));
        if (result.isEmpty()) return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.notFound("QualityAssessment", id.toString()));
        return ResponseEntity.ok(QualityAssessmentResourceFromEntityAssembler.toResourceFromEntity(result.get()));
    }
}
