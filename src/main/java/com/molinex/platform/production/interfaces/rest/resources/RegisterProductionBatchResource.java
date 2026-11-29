package com.molinex.platform.production.interfaces.rest.resources;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record RegisterProductionBatchResource(@NotBlank(message = "{validation.not-blank}") @Size(max = 50, message = "{validation.size}") @io.swagger.v3.oas.annotations.media.Schema(example="MCH-001") String code, @NotNull(message = "{validation.not-null}") @Positive(message = "{validation.positive}") @io.swagger.v3.oas.annotations.media.Schema(example="1") Long receptionId, @NotNull(message = "{validation.not-null}") @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant registeredAt) {
}
