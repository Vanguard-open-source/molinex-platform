package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.queryservices.SubscriptionPlanQueryService;
import com.molinex.platform.commercial.domain.model.entities.SubscriptionPlan;
import com.molinex.platform.commercial.domain.model.queries.*;
import com.molinex.platform.commercial.interfaces.rest.resources.SubscriptionPlanResource;
import com.molinex.platform.commercial.interfaces.rest.transform.SubscriptionPlanResourceAssembler;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
@RequestMapping(value = "/api/v1/plans", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Subscription plans")
@ApiResponse(responseCode = "400", description = "Invalid plan code", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
public class SubscriptionPlansController {
    private final SubscriptionPlanQueryService queries;

    @GetMapping @SecurityRequirements @Operation(summary = "Compare published plans and their commercial conditions")
    @ApiResponse(responseCode = "200", description = "Plan catalog", content = @Content(array = @ArraySchema(schema = @Schema(implementation = SubscriptionPlanResource.class))))
    public ResponseEntity<?> getAll(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetPlanCatalogQuery()).stream()
                .map(plan -> SubscriptionPlanResourceAssembler.toResource(plan, LocaleContextHolder.getLocale())).toList());
    }

    @GetMapping("/{code}") @SecurityRequirements @Operation(summary = "Get a published plan by business code")
    @ApiResponse(responseCode = "200", description = "Published plan", content = @Content(schema = @Schema(implementation = SubscriptionPlanResource.class)))
    @ApiResponse(responseCode = "404", description = "Plan not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getByCode(@PathVariable String code,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = queries.handle(new GetSubscriptionPlanByCodeQuery(code))
                .<Result<SubscriptionPlan, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("Plan", code)));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,
                plan -> SubscriptionPlanResourceAssembler.toResource(plan, LocaleContextHolder.getLocale()), HttpStatus.OK);
    }
}

