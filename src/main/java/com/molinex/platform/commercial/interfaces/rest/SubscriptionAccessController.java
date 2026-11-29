package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.queryservices.SubscriptionAccessQueryService;
import com.molinex.platform.commercial.domain.model.queries.GetSubscriptionAccessQuery;
import com.molinex.platform.commercial.interfaces.rest.resources.SubscriptionAccessResource;
import com.molinex.platform.commercial.interfaces.rest.transform.SubscriptionPlanResourceAssembler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController @RequiredArgsConstructor @Tag(name="Mill subscriptions")
@RequestMapping(value="/api/v1/subscription-access",produces=MediaType.APPLICATION_JSON_VALUE)
@PreAuthorize("hasAnyRole('ADMINISTRATOR','OPERATOR','TECHNICIAN')")
public class SubscriptionAccessController {
    private final SubscriptionAccessQueryService queries;
    @GetMapping @Operation(summary="Read the selected mill's active plan benefits without billing information")
    @ApiResponse(responseCode="200",description="Plan feature flags; existing role permissions still apply",content=@Content(schema=@Schema(implementation=SubscriptionAccessResource.class)))
    @ApiResponse(responseCode="400",description="Invalid request headers",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class)))
    @ApiResponse(responseCode="500",description="Unexpected server failure",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource.class)))
    public SubscriptionAccessResource get(@RequestHeader(value="Accept-Language",required=false) String acceptLanguage) {
        var features=queries.handle(new GetSubscriptionAccessQuery());
        return new SubscriptionAccessResource(!features.isEmpty(),SubscriptionPlanResourceAssembler.features(features,LocaleContextHolder.getLocale()));
    }
}
