package com.molinex.platform.commercial.interfaces.rest.resources;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
@Schema(description="Stripe-hosted checkout for the same visitor purchase")
public record PlanPurchaseCheckoutResource(@Schema(description="HTTPS Stripe checkout URL") String url,
 @Schema(description="Checkout expiration time in UTC") Instant expiresAt) {}
