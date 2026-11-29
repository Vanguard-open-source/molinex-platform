package com.molinex.platform.iam.interfaces.rest;

import com.molinex.platform.iam.application.commandservices.MillCommandService;
import com.molinex.platform.iam.domain.model.commands.RegisterMillOwnerCommand;
import com.molinex.platform.iam.interfaces.rest.resources.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController @RequiredArgsConstructor
@RequestMapping(value = "/api/v1/registrations", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Customer onboarding")
public class RegistrationsController {
    private final com.molinex.platform.iam.application.commandservices.PaidOwnerRegistrationCommandService commands;
    @PostMapping @SecurityRequirements
    @Operation(summary = "Register a paid customer, mill and initial administrator membership")
    @ApiResponse(responseCode = "201", description = "Customer and mill registered", content = @Content(schema = @Schema(implementation = OwnerRegistrationResource.class)))
    @ApiResponse(responseCode = "400", description = "Invalid registration", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "409", description = "Email already registered", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "422", description = "A paid unclaimed purchase and its private recovery credential are required")
    @ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> register(@Valid @RequestBody RegisterMillOwnerResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new com.molinex.platform.iam.domain.model.commands.RegisterPaidMillOwnerCommand(new RegisterMillOwnerCommand(
                resource.email(), resource.password(), resource.fullName(), resource.millName(), resource.companyName()), resource.purchaseId(), resource.purchaseToken())),
                result -> new OwnerRegistrationResource(result.userId().value(), result.millId().value()),
                HttpStatus.CREATED, result -> URI.create("/api/v1/mills/" + result.millId().value()));
    }
}

