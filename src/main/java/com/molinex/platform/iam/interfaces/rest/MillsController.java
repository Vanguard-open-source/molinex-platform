package com.molinex.platform.iam.interfaces.rest;

import com.molinex.platform.iam.application.commandservices.MillCommandService;
import com.molinex.platform.iam.application.queryservices.*;
import com.molinex.platform.iam.domain.model.commands.CreateMillCommand;
import com.molinex.platform.iam.domain.model.queries.*;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.interfaces.rest.resources.*;
import com.molinex.platform.iam.interfaces.rest.transform.MillResourceAssembler;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController @RequiredArgsConstructor
@RequestMapping(value = "/api/v1/mills", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Mills and memberships")
@ApiResponse(responseCode = "400", description = "Invalid fields or identifiers", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
public class MillsController {
    private final MillCommandService commands;
    private final MillQueryService queries;

    @GetMapping @Operation(summary = "List the authenticated account's mills and memberships")
    @ApiResponse(responseCode = "200", description = "Accessible mills", content = @Content(array = @ArraySchema(schema = @Schema(implementation = MillResource.class))))
    public ResponseEntity<?> getAll(Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetUserMillsQuery(currentUser(authentication))).stream()
                .map(MillResourceAssembler::toResource).toList());
    }

    @GetMapping("/{id}") @Operation(summary = "Get one of the authenticated account's mills")
    @ApiResponse(responseCode = "200", description = "Accessible mill", content = @Content(schema = @Schema(implementation = MillResource.class)))
    @ApiResponse(responseCode = "404", description = "Mill is not accessible", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getById(@PathVariable Long id, Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetUserMillByIdQuery(currentUser(authentication), new MillId(id)))
                .<Result<MillAccess, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("Mill", id.toString())));
        return ResponseEntityAssembler.toResponseEntityFromResult(result, MillResourceAssembler::toResource, HttpStatus.OK);
    }

    @PostMapping @Operation(summary = "Create another mill with the authenticated account as its initial administrator")
    @ApiResponse(responseCode = "201", description = "Mill registered", content = @Content(schema = @Schema(implementation = MillResource.class)))
    public ResponseEntity<?> create(@Valid @RequestBody CreateMillResource resource, Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new CreateMillCommand(
                currentUser(authentication), resource.name(), resource.companyName())),
                mill -> MillResourceAssembler.toResource(mill, Role.ADMINISTRATOR), HttpStatus.CREATED,
                mill -> URI.create("/api/v1/mills/" + mill.getId().value()));
    }

    private UserId currentUser(Authentication authentication) { return new UserId(Integer.valueOf(authentication.getName())); }
}

