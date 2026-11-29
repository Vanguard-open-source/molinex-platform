package com.molinex.platform.iam.interfaces.rest;
import com.molinex.platform.iam.application.commandservices.UserCommandService;
import com.molinex.platform.iam.domain.model.commands.*;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.interfaces.rest.resources.*;
import com.molinex.platform.iam.interfaces.rest.transform.UserResourceFromEntityAssembler;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController @RequiredArgsConstructor
@RequestMapping(value = "/api/v1/memberships", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Mill memberships")
@PreAuthorize("hasRole('ADMINISTRATOR')")
@ApiResponse(responseCode = "400", description = "Invalid membership request", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "404", description = "Account or membership not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
public class MembershipsController {
    private final UserCommandService commands;
    private final CurrentMillProvider currentMill;

    @PostMapping @Operation(summary = "Add an existing account to the selected mill by email")
    @ApiResponse(responseCode = "201", description = "Membership granted", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "409", description = "Account already belongs to this mill", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> create(@Valid @RequestBody GrantMillMembershipResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(new GrantMillMembershipCommand(resource.email(), resource.role())),
                user -> UserResourceFromEntityAssembler.toResourceFromEntity(user, currentMill.requireMillId()),
                HttpStatus.CREATED, user -> URI.create("/api/v1/users/" + user.getId().value()));
    }

    @DeleteMapping("/{userId}") @Operation(summary = "Revoke an account's access to the selected mill")
    @ApiResponse(responseCode = "204", description = "Membership revoked")
    public ResponseEntity<?> delete(@PathVariable Integer userId,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(new RevokeMillMembershipCommand(new UserId(userId))), ignored -> null, HttpStatus.NO_CONTENT);
    }
}

