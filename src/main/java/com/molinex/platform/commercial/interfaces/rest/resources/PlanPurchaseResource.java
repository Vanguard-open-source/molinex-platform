package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
@Schema(description="Purchase state. No private recovery credential or Stripe secret is returned.")
public record PlanPurchaseResource(UUID id,@Schema(example="buyer@example.test") String email,PlanCode planCode,PurchaseState state) {}
