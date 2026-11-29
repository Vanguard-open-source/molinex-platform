package com.molinex.platform.iam.interfaces.rest;

import com.molinex.platform.iam.interfaces.rest.resources.RoleResource;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.molinex.platform.iam.application.queryservices.RoleQueryService;
import com.molinex.platform.iam.domain.model.queries.GetAllRolesQuery;

@RestController
@RequestMapping(value = "/api/v1/roles", produces = "application/json")
@Tag(name = "Roles")
public class RolesController {
    private final RoleQueryService queries;

    public RolesController(RoleQueryService queries) { this.queries = queries; }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    @Operation(summary = "List the roles available for staff registration")
    @ApiResponse(responseCode = "200", description = "Available staff roles", content = @Content(array = @ArraySchema(schema = @Schema(implementation = RoleResource.class))))
    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "403", description = "Administrator permission is required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getAll(
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetAllRolesQuery()).stream().map(RoleResource::new).toList());
    }
}

