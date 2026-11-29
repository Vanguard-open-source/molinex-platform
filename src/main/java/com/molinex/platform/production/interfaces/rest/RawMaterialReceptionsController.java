package com.molinex.platform.production.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;

import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.queries.GetAllRawMaterialReceptionsQuery;
import com.molinex.platform.production.domain.model.queries.GetRawMaterialReceptionByIdQuery;
import com.molinex.platform.shared.application.result.Result;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.RequestHeader;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import com.molinex.platform.production.application.commandservices.RawMaterialReceptionCommandService;
import com.molinex.platform.production.application.queryservices.RawMaterialReceptionQueryService;
import com.molinex.platform.production.interfaces.rest.resources.RawMaterialReceptionResource;
import com.molinex.platform.production.interfaces.rest.resources.RecordRawMaterialReceptionResource;
import com.molinex.platform.production.interfaces.rest.transform.RawMaterialReceptionAssembler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping(value="/api/v1/raw-material-receptions", produces=org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'OPERATOR') and @productionSubscriptionAccess.productionRecords()")
public class RawMaterialReceptionsController {

    private final RawMaterialReceptionCommandService commands;
    private final RawMaterialReceptionQueryService queries;

    public RawMaterialReceptionsController(RawMaterialReceptionCommandService commands,
                                           RawMaterialReceptionQueryService queries) {
        this.commands = commands;
        this.queries = queries;
    }

    @PostMapping
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @ApiResponse(responseCode = "201", description = "Resource created", content = @Content(schema = @Schema(implementation = com.molinex.platform.production.interfaces.rest.resources.RawMaterialReceptionResource.class)))
    public ResponseEntity<?> create(@jakarta.validation.Valid @RequestBody RecordRawMaterialReceptionResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = commands.handle(RawMaterialReceptionAssembler.toCommand(resource))
                .flatMap(id -> queries.handle(new GetRawMaterialReceptionByIdQuery(id.value()))
                        .<Result<RawMaterialReception, ApplicationError>>map(Result::success)
                        .orElseGet(() -> Result.failure(ApplicationError.notFound("RawMaterialReception", id.value().toString()))));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                RawMaterialReceptionAssembler::toResource, HttpStatus.CREATED,
                reception -> ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                        .buildAndExpand(reception.getId().value()).toUri());
    }

    @GetMapping
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields, JSON, identifiers or query parameters\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples = @io.swagger.v3.oas.annotations.media.ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server failure\"}")))
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = com.molinex.platform.production.interfaces.rest.resources.RawMaterialReceptionResource.class))))
    public ResponseEntity<?> getAll(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetAllRawMaterialReceptionsQuery()).stream()
                .map(RawMaterialReceptionAssembler::toResource).toList());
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
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(schema = @Schema(implementation = com.molinex.platform.production.interfaces.rest.resources.RawMaterialReceptionResource.class)))
    public ResponseEntity<?> getById(@PathVariable long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetRawMaterialReceptionByIdQuery(id))
                .<Result<RawMaterialReception, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("RawMaterialReception", String.valueOf(id))));
        return ResponseEntityAssembler.toResponseEntityFromResult(result, RawMaterialReceptionAssembler::toResource, HttpStatus.OK);
    }
}
