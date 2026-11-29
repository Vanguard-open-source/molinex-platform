package com.molinex.platform.commercial.interfaces.rest.resources;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanCode;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record StartPlanPurchaseResource(@NotNull UUID id,@NotBlank @Email @Size(max=254) String email,@NotNull PlanCode planCode) {}
