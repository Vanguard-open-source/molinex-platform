package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCommandService;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCancellationCommandService;
import com.molinex.platform.commercial.application.queryservices.SubscriptionQueryService;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.domain.model.queries.*;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import com.molinex.platform.commercial.interfaces.rest.resources.*;
import com.molinex.platform.commercial.interfaces.rest.transform.SubscriptionResourceAssembler;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;

@RestController @RequiredArgsConstructor
@RequestMapping(value = "/api/v1/subscriptions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Mill subscriptions") @PreAuthorize("hasRole('ADMINISTRATOR')")
@ApiResponse(responseCode = "400", description = "Invalid subscription request", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "409", description = "A current subscription already exists or a concurrent write conflicted", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "422", description = "Quotation is required or the subscription transition is not allowed", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
@ApiResponse(responseCode = "500", description = "Unexpected server failure", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
public class SubscriptionsController {
    private final SubscriptionCommandService commands;
    private final SubscriptionQueryService queries;
    private final SubscriptionCancellationCommandService cancellations;

    @PostMapping @Operation(summary = "Request a pending subscription using the server's published price")
    @ApiResponse(responseCode = "201", description = "Subscription pending payment", content = @Content(schema = @Schema(implementation = SubscriptionResource.class)))
    @ApiResponse(responseCode = "404", description = "Plan or newly created subscription not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> create(@Valid @RequestBody RequestSubscriptionResource resource,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        var result = commands.handle(new RequestSubscriptionCommand(resource.planCode())).flatMap(id ->
                queries.handle(new GetSubscriptionByIdQuery(id)).<Result<Subscription, ApplicationError>>map(Result::success)
                        .orElseGet(() -> Result.failure(ApplicationError.notFound("Subscription", id.value().toString()))));
        return ResponseEntityAssembler.toResponseEntityFromResult(result, this::toResource, HttpStatus.CREATED,
                subscription -> URI.create("/api/v1/subscriptions/" + subscription.getId().value()));
    }

    @GetMapping @Operation(summary = "List the selected mill's subscription history")
    @ApiResponse(responseCode = "200", description = "Subscriptions owned by the selected mill", content = @Content(array = @ArraySchema(schema = @Schema(implementation = SubscriptionResource.class))))
    public ResponseEntity<?> getAll(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntity.ok(queries.handle(new GetSubscriptionsQuery()).stream().map(this::toResource).toList());
    }

    @GetMapping("/current") @Operation(summary = "Get the selected mill's current subscription")
    @ApiResponse(responseCode = "200", description = "Current subscription", content = @Content(schema = @Schema(implementation = SubscriptionResource.class)))
    @ApiResponse(responseCode = "404", description = "No current subscription", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> current(@RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return response(queries.handle(new GetCurrentSubscriptionQuery()), "current");
    }

    @GetMapping("/{id}") @Operation(summary = "Get a subscription owned by the selected mill")
    @ApiResponse(responseCode = "200", description = "Subscription", content = @Content(schema = @Schema(implementation = SubscriptionResource.class)))
    @ApiResponse(responseCode = "404", description = "Subscription not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> getById(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return response(queries.handle(new GetSubscriptionByIdQuery(new SubscriptionId(id))), id.toString());
    }

    @DeleteMapping("/{id}") @Operation(summary = "Cancel a subscription that is pending payment")
    @ApiResponse(responseCode = "503", description = "Payment link expiry could not be confirmed; retry cancellation", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    @ApiResponse(responseCode = "204", description = "Pending subscription canceled")
    @ApiResponse(responseCode = "404", description = "Subscription not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ApiProblemResource.class)))
    public ResponseEntity<?> cancel(@PathVariable Long id,
            @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) {
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new CancelPendingSubscriptionCommand(new SubscriptionId(id))),
                ignored -> null, HttpStatus.NO_CONTENT);
    }

    @PutMapping("/{id}/cancellation") @Operation(summary="Stop renewal at the end of the paid subscription period")
    @ApiResponse(responseCode="200",description="Provider-confirmed cancellation schedule; paid access is retained until period end",content=@Content(schema=@Schema(implementation=SubscriptionResource.class)))
    @ApiResponse(responseCode="404",description="Subscription not found in the selected mill",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="503",description="Provider cancellation could not be confirmed; retry safely",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    public ResponseEntity<?> scheduleCancellation(@PathVariable Long id,
            @RequestBody(required=false) ScheduleSubscriptionCancellationResource resource,
            @RequestHeader(value="Accept-Language",required=false) String acceptLanguage) {
        var result=cancellations.handle(new ScheduleSubscriptionCancellationCommand(new SubscriptionId(id))).flatMap(value->
                queries.handle(new GetSubscriptionByIdQuery(value)).<Result<Subscription,ApplicationError>>map(Result::success)
                    .orElseGet(()->Result.failure(ApplicationError.notFound("Subscription",value.value().toString()))));
        return ResponseEntityAssembler.toResponseEntityFromResult(result,this::toResource,HttpStatus.OK);
    }

    private ResponseEntity<?> response(java.util.Optional<Subscription> value, String identifier) {
        var result = value.<Result<Subscription, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("Subscription", identifier)));
        return ResponseEntityAssembler.toResponseEntityFromResult(result, this::toResource, HttpStatus.OK);
    }
    private SubscriptionResource toResource(Subscription subscription) {
        return SubscriptionResourceAssembler.toResource(subscription, LocaleContextHolder.getLocale());
    }
}

