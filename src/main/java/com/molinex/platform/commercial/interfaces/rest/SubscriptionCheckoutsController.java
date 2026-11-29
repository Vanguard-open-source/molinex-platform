package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCheckoutCommandService;
import com.molinex.platform.commercial.domain.model.commands.CreateSubscriptionCheckoutCommand;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import com.molinex.platform.commercial.interfaces.rest.resources.*;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController @RequiredArgsConstructor @Tag(name="Mill subscriptions")
@RequestMapping(value="/api/v1/subscriptions/{id}/checkout",produces=MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class SubscriptionCheckoutsController {
    private final SubscriptionCheckoutCommandService commands;
    @PostMapping @Operation(summary="Create or reuse the selected mill's sandbox payment link")
    @ApiResponse(responseCode="201",description="Hosted payment link",content=@Content(schema=@Schema(implementation=SubscriptionCheckoutResource.class)))
    @ApiResponse(responseCode="400",description="Invalid identifier or unsupported request fields",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="404",description="Subscription not found in the selected mill",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="409",description="Concurrent persistence conflict",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="422",description="Subscription or checkout is no longer pending",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="503",description="Payment integration is disabled or temporarily unavailable",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="500",description="Unexpected server failure",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    public ResponseEntity<?> create(@PathVariable Long id,@RequestBody(required=false) RequestCheckoutResource body,
                                   @RequestHeader(value="Accept-Language",required=false) String language) {
        return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new CreateSubscriptionCheckoutCommand(new SubscriptionId(id))),
                value->new SubscriptionCheckoutResource(value.id(),value.url(),value.expiresAt()),HttpStatus.CREATED);
    }
}
