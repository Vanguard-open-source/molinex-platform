package com.molinex.platform.iam.interfaces.rest;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;

import com.molinex.platform.iam.application.commandservices.UserCommandService;
import com.molinex.platform.iam.application.queryservices.UserQueryService;
import com.molinex.platform.iam.domain.model.commands.*;
import com.molinex.platform.iam.domain.model.queries.*;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.interfaces.rest.resources.*;
import com.molinex.platform.iam.interfaces.rest.transform.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/v1/users", produces = "application/json")
@Tag(name = "Users")
@ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
public class UsersController {
    private final UserCommandService commands;
    private final UserQueryService queries;
    private final CurrentMillProvider currentMill;

    public UsersController(UserCommandService commands, UserQueryService queries, CurrentMillProvider currentMill) {
        this.commands = commands;
        this.queries = queries;
        this.currentMill = currentMill;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "Register an authorized staff account")
    @ApiResponse(responseCode = "201", description = "User registered", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "409", description = "Email is already registered", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "403", description = "Administrator permission is required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> create(@Valid @RequestBody RegisterUserResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(RegisterUserCommandFromResourceAssembler.toCommandFromResource(resource)),
                this::toResource, HttpStatus.CREATED,
                user -> java.net.URI.create("/api/v1/users/" + user.getId().value()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "List staff accounts")
    @ApiResponse(responseCode = "200", description = "Staff accounts", content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserResource.class))))
    @ApiResponse(responseCode = "403", description = "Administrator permission is required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getAll(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetAllUsersQuery()).stream()
                .map(this::toResource).toList());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "Get a staff account by ID")
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "404", description = "User does not exist", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "403", description = "Administrator permission is required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getById(@PathVariable int id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetUserByIdQuery(new UserId(id)))
                .<Result<User, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("User", String.valueOf(id))));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                this::toResource, HttpStatus.OK);
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "Change a staff account role")
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "404", description = "User does not exist", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "403", description = "Administrator permission is required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> changeRole(@PathVariable int id, @Valid @RequestBody ChangeUserRoleResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(new ChangeUserRoleCommand(new UserId(id), resource.role())),
                this::toResource, HttpStatus.OK);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the authenticated user's profile")
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "404", description = "Current account does not exist", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getOwnProfile(Authentication authentication,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var userId = currentUserId(authentication);
        var result = queries.handle(new GetUserByIdQuery(userId))
                .<Result<User, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("User", userId.value().toString())));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                this::toResource, HttpStatus.OK);
    }

    @PutMapping("/me")
    @Operation(summary = "Update the authenticated user's own profile")
    @ApiResponse(responseCode = "200", description = "Successful operation", content = @Content(schema = @Schema(implementation = UserResource.class)))
    @ApiResponse(responseCode = "404", description = "Current account does not exist", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> updateOwnProfile(Authentication authentication,
            @Valid @RequestBody UpdateUserProfileResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(
                commands.handle(new UpdateUserProfileCommand(currentUserId(authentication), resource.fullName())),
                this::toResource, HttpStatus.OK);
    }

    private UserResource toResource(User user) {
        return UserResourceFromEntityAssembler.toResourceFromEntity(user, currentMill.currentMillId().orElse(null));
    }

    private UserId currentUserId(Authentication authentication) {
        return new UserId(Integer.valueOf(authentication.getName()));
    }
}

