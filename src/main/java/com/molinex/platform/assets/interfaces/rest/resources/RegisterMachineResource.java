package com.molinex.platform.assets.interfaces.rest.resources;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import com.molinex.platform.assets.domain.model.valueobjects.MachineStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterMachineResource(
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="MCH-001") String code,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Rice husker") String name,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="H-200") String model,
        @NotNull(message = "{validation.not-null}")
        MachineStatus status,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant statusChangedAt
) {
}
