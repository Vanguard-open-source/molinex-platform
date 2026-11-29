package com.molinex.platform.iam.interfaces.rest;

import lombok.RequiredArgsConstructor;

import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import com.molinex.platform.iam.application.commandservices.AuthenticationCommandService;
import com.molinex.platform.iam.interfaces.rest.resources.AuthenticateUserResource;
import com.molinex.platform.iam.interfaces.rest.resources.AuthenticatedUserResource;
import com.molinex.platform.iam.interfaces.rest.transform.AuthenticateUserCommandFromResourceAssembler;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

@RestController
@RequestMapping("/api/v1/tokens")
@RequiredArgsConstructor
@Tag(name = "Tokens")
public class TokensController {
    private final AuthenticationCommandService commands;

    @PostMapping
    @ApiResponse(responseCode = "400", description = "Invalid fields, JSON, identifiers or query parameters",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblemResource.class),
                    examples = @ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/validation-error\",\"title\":\"Validation Error\",\"status\":400,\"detail\":\"Validation failed: request-body\",\"code\":\"VALIDATION_ERROR\"}")))
    @ApiResponse(responseCode = "401", description = "Invalid credentials or inactive account",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblemResource.class),
                    examples = @ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/authentication-error\",\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"Invalid credentials\",\"code\":\"AUTHENTICATION_ERROR\"}")))
    @ApiResponse(responseCode = "500", description = "Unexpected server failure",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblemResource.class),
                    examples = @ExampleObject(name = "response", value = "{\"type\":\"/api/v1/errors/unexpected-error\",\"title\":\"Internal Server Error\",\"status\":500,\"detail\":\"Unexpected error in global-exception-handler\",\"code\":\"UNEXPECTED_ERROR\"}")))
    @ApiResponse(responseCode = "503", description = "JWT signing is not configured",
            content = @Content(mediaType = "application/problem+json",
                    schema = @Schema(implementation = ApiProblemResource.class),
                    examples = @ExampleObject(name = "response", value = "{\"type\":\"about:blank\",\"title\":\"Service Unavailable\",\"status\":503,\"detail\":\"JWT signing is unavailable\",\"code\":\"HTTP_503\"}")))
    @SecurityRequirements
    @Operation(summary = "Authenticate by email and issue a stateless JWT")
    @ApiResponse(responseCode = "201", description = "Token issued",
            content = @Content(schema = @Schema(implementation = AuthenticatedUserResource.class)))
    public ResponseEntity<?> create(
            @RequestBody
            AuthenticateUserResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(AuthenticateUserCommandFromResourceAssembler.toCommandFromResource(resource)),
                r -> new AuthenticatedUserResource(r.id(), r.email(), r.role(), r.token()), HttpStatus.CREATED);
    }
}
