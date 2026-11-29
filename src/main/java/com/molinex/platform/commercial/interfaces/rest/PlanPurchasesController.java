package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.commandservices.PlanPurchaseCommandService;
import com.molinex.platform.commercial.application.queryservices.PlanPurchaseQueryService;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.domain.model.queries.GetPlanPurchaseQuery;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.interfaces.rest.resources.*;
import com.molinex.platform.commercial.interfaces.rest.transform.*;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.UUID;
import java.net.URI;
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.*;
@RestController @RequiredArgsConstructor
@RequestMapping(value="/api/v1/purchases",produces=MediaType.APPLICATION_JSON_VALUE)
@Tag(name="Purchase before registration")
@ApiResponse(responseCode="400",description="Invalid fields or missing recovery header",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
@ApiResponse(responseCode="404",description="Purchase missing or private credential invalid",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
@ApiResponse(responseCode="409",description="Existing account, different request or purchase no longer available",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
@ApiResponse(responseCode="422",description="Selected plan requires a quotation",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
@ApiResponse(responseCode="503",description="Stripe sandbox unavailable",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
@ApiResponse(responseCode="500",description="Unexpected failure; retry with the same purchase",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
public class PlanPurchasesController {
 private final PlanPurchaseCommandService commands;
 private final PlanPurchaseQueryService queries;
 @PostMapping @Operation(summary="Reserve an idempotent purchase before account registration")
 @ApiResponse(responseCode="201",description="Purchase reserved, or the same request safely resumed",content=@Content(schema=@Schema(implementation=PlanPurchaseResource.class)))
 public ResponseEntity<?> start(@Valid @RequestBody StartPlanPurchaseResource resource,@RequestHeader("X-Purchase-Token") String token,@RequestHeader(value="Accept-Language",required=false) String language){
  return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(StartPlanPurchaseCommandFromResourceAssembler.toCommand(resource,token)),
   PlanPurchaseResourceAssembler::toResource,HttpStatus.CREATED,p->URI.create("/api/v1/purchases/"+p.getId()));
 }
 @GetMapping("/{id}") @Operation(summary="Read the purchase state using its private recovery credential")
 @ApiResponse(responseCode="200",description="Authoritative persisted purchase state",content=@Content(schema=@Schema(implementation=PlanPurchaseResource.class)))
 public ResponseEntity<?> get(@PathVariable UUID id,@RequestHeader("X-Purchase-Token") String token,@RequestHeader(value="Accept-Language",required=false) String language){
  var result=queries.handle(new GetPlanPurchaseQuery(id,token)).<Result<PlanPurchase,ApplicationError>>map(Result::success)
   .orElseGet(()->Result.failure(ApplicationError.notFound("Purchase","private")));
  return ResponseEntityAssembler.toResponseEntityFromResult(result,PlanPurchaseResourceAssembler::toResource,HttpStatus.OK);
 }
 @PostMapping("/{id}/cancel") @Operation(summary="Expire an unpaid checkout before choosing another plan")
 @ApiResponse(responseCode="200",description="Unpaid purchase expired; completed payments are never canceled here",content=@Content(schema=@Schema(implementation=PlanPurchaseResource.class)))
 public ResponseEntity<?> cancel(@PathVariable UUID id,@RequestHeader("X-Purchase-Token") String token,@RequestHeader(value="Accept-Language",required=false) String language){
  return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new CancelPlanPurchaseCommand(id,token)),PlanPurchaseResourceAssembler::toResource,HttpStatus.OK);
 }
 @PostMapping("/{id}/checkout") @Operation(summary="Open or resume the same Stripe sandbox checkout")
 @ApiResponse(responseCode="200",description="Stripe-hosted checkout URL and expiration",content=@Content(schema=@Schema(implementation=PlanPurchaseCheckoutResource.class)))
 public ResponseEntity<?> checkout(@PathVariable UUID id,@RequestHeader("X-Purchase-Token") String token,@RequestHeader(value="Accept-Language",required=false) String language){
  return ResponseEntityAssembler.toResponseEntityFromResult(commands.handle(new CreatePlanPurchaseCheckoutCommand(id,token)),PlanPurchaseCheckoutResourceAssembler::toResource,HttpStatus.OK);
 }
}
