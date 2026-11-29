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
@RequestMapping(value="/api/v1/operational-anomalies", produces=MediaType.APPLICATION_JSON_VALUE)
@Tag(name="OperationalAnomaly")
@ApiResponse(responseCode="400", description="Invalid fields or parameters", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Invalid fields or parameters\"}")))
@ApiResponse(responseCode="500", description="Unexpected server error", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected server error\"}")))
@PreAuthorize("hasAnyRole('ADMINISTRATOR', 'TECHNICIAN') and @intelligenceSubscriptionAccess.alerts()")
public class AnomaliesController {
    private final IntelligenceCommandService commands;
    private final IntelligenceQueryService queries;
    @GetMapping
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", array=@ArraySchema(schema=@Schema(implementation=OperationalAnomalyResource.class))))
    public ResponseEntity<?> getAll(@RequestParam(required=false) Long machineId, @RequestParam(required=false) AnomalyStatus status,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetOperationalAnomaliesQuery(machineId,status)).stream().map(IntelligenceResourceAssembler::toResource).toList());
    }
    @GetMapping("/{id}")
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", schema=@Schema(implementation=OperationalAnomalyResource.class)))
    @ApiResponse(responseCode="404", description="OperationalAnomaly was not found", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"OperationalAnomaly was not found\"}")))
    public ResponseEntity<?> getById(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetOperationalAnomalyByIdQuery(id));
        return result.<ResponseEntity<?>>map(value -> ResponseEntity.ok(IntelligenceResourceAssembler.toResource(value)))
                .orElseGet(() -> ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(ApplicationError.notFound("OperationalAnomaly", id.toString())));
    }

    @PutMapping("/{id}/acknowledgement")
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", schema=@Schema(implementation=OperationalAnomalyResource.class)))
    @ApiResponse(responseCode="404", description="OperationalAnomaly was not found", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"OperationalAnomaly was not found\"}")))
    @ApiResponse(responseCode="409", description="The requested lifecycle transition is not allowed", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/conflict\",\"title\":\"Conflict\",\"status\":409,\"detail\":\"The requested lifecycle transition is not allowed\"}")))
    public ResponseEntity<?> action0(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        new GetOperationalAnomalyByIdQuery(id);
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new AcknowledgeAnomalyCommand(id)),
                IntelligenceResourceAssembler::toResource, HttpStatus.OK);
    }

    @PutMapping("/{id}/resolution")
    @ApiResponse(responseCode="200", description="Successful operation", content=@Content(mediaType="application/json", schema=@Schema(implementation=OperationalAnomalyResource.class)))
    @ApiResponse(responseCode="404", description="OperationalAnomaly was not found", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"OperationalAnomaly was not found\"}")))
    @ApiResponse(responseCode="409", description="The requested lifecycle transition is not allowed", content=@Content(mediaType="application/problem+json", schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class), examples=@ExampleObject(name="response",value="{\"type\":\"/api/v1/errors/conflict\",\"title\":\"Conflict\",\"status\":409,\"detail\":\"The requested lifecycle transition is not allowed\"}")))
    public ResponseEntity<?> action1(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        new GetOperationalAnomalyByIdQuery(id);
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new ResolveAnomalyCommand(id)),
                IntelligenceResourceAssembler::toResource, HttpStatus.OK);
    }
}
