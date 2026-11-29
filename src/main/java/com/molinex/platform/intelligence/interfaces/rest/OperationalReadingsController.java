package com.molinex.platform.intelligence.interfaces.rest;
import org.springframework.security.access.prepost.PreAuthorize;

import com.molinex.platform.intelligence.application.commandservices.IntelligenceCommandService;
import com.molinex.platform.intelligence.application.queryservices.IntelligenceQueryService;
import com.molinex.platform.intelligence.domain.model.commands.*;
import com.molinex.platform.intelligence.domain.model.queries.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.interfaces.rest.resources.*;
import com.molinex.platform.intelligence.interfaces.rest.transform.IntelligenceResourceAssembler;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.*;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController @RequiredArgsConstructor
@RequestMapping(value="/api/v1/operational-readings", produces=MediaType.APPLICATION_JSON_VALUE)
@Tag(name="Operational readings")
@ApiResponse(responseCode="400", description="Invalid fields or parameters", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields or parameters\"}")))
@ApiResponse(responseCode="500", description="Unexpected server error", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server error\"}")))
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'TECHNICIAN') and @intelligenceSubscriptionAccess.readings()")
public class OperationalReadingsController {
    private final IntelligenceCommandService commands;
    private final IntelligenceQueryService queries;
    @PostMapping
    @ApiResponse(responseCode="201", description="Resource created", content=@Content(mediaType="application/json", schema=@Schema(implementation=OperationalReadingResource.class)))
    @ApiResponse(responseCode="404", description="Machine was not found", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Machine was not found\"}")))
    public ResponseEntity<?> ingest(@Valid @RequestBody SensorReadingResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = commands.handle(IntelligenceResourceAssembler.toCommand(resource));
        if (!result.isSuccess()) return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(result.error());
        var body = IntelligenceResourceAssembler.toResource(result.value());
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}").buildAndExpand(body.id()).toUri()).body(body);
    }
    @GetMapping
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", array=@ArraySchema(schema=@Schema(implementation=OperationalReadingResource.class))))
    public ResponseEntity<?> getHistory(@RequestParam(required=false) Long machineId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetOperationalReadingsQuery(machineId)).stream().map(IntelligenceResourceAssembler::toResource).toList());
    }
    @GetMapping("/{id}")
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", schema=@Schema(implementation=OperationalReadingResource.class)))
    @ApiResponse(responseCode="404", description="Operational reading was not found", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Operational reading was not found\"}")))
    public ResponseEntity<?> getById(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetOperationalReadingByIdQuery(id));
        return result.<ResponseEntity<?>>map(value -> ResponseEntity.ok(IntelligenceResourceAssembler.toResource(value)))
                .orElseGet(() -> ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(ApplicationError.notFound("OperationalReading", id.toString())));
    }
}
