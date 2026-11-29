package com.molinex.platform.commercial.interfaces.rest;
import com.molinex.platform.commercial.application.commandservices.PaymentNotificationCommandService;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.PaymentGatewayException;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.PaymentNotificationVerifier;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.molinex.platform.shared.interfaces.rest.resources.ApiProblemResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController @RequiredArgsConstructor @Tag(name="Payment notifications")
@RequestMapping(value="/api/v1/payments/stripe/webhook",produces=MediaType.APPLICATION_JSON_VALUE)
public class StripeWebhooksController {
    private final PaymentNotificationVerifier verifier;
    private final PaymentNotificationCommandService payments;
    @PostMapping(consumes=MediaType.APPLICATION_JSON_VALUE) @SecurityRequirements
    @Operation(summary="Receive authenticated Stripe sandbox notifications")
    @ApiResponse(responseCode="200",description="Notification processed, already received or unrelated")
    @ApiResponse(responseCode="400",description="Invalid signature, timestamp or sandbox snapshot payload",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="503",description="Provider or payment processing unavailable; retry delivery",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    @ApiResponse(responseCode="500",description="Processing failed; retry delivery",content=@Content(mediaType="application/problem+json",schema=@Schema(implementation=ApiProblemResource.class)))
    public ResponseEntity<?> receive(@io.swagger.v3.oas.annotations.parameters.RequestBody(required=true,
            content=@Content(mediaType="application/json",schema=@Schema(type="object"))) @RequestBody byte[] body,
                                    @io.swagger.v3.oas.annotations.Parameter(required=true,description="Stripe signature for the unmodified event body")
                                    @RequestHeader(value="Stripe-Signature",required=false) String signature,
                                    @RequestHeader(value="Accept-Language",required=false) String language) {
        try { payments.handle(verifier.verify(body,signature));return ResponseEntity.ok().build(); }
        catch(PaymentGatewayException | org.springframework.dao.DataAccessException ex) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                    new ApplicationError("PAYMENT_UNAVAILABLE","Payment service is unavailable","error.payment-unavailable.message"));
        }
    }
}
