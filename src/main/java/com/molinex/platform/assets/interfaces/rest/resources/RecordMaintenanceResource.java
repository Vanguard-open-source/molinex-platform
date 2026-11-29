package com.molinex.platform.assets.interfaces.rest.resources;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import com.molinex.platform.assets.domain.model.valueobjects.MaintenanceType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record RecordMaintenanceResource(
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long machineId,
        @NotNull(message = "{validation.not-null}")
        MaintenanceType type,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant performedAt,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Preventive inspection") String description,
        @NotNull(message = "{validation.not-null}")
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long responsiblePrincipalId,
        @NotBlank(message = "{validation.not-blank}")
        @io.swagger.v3.oas.annotations.media.Schema(example="Ana Perez") String responsibleDisplayName,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long anomalyId,
        @io.swagger.v3.oas.annotations.media.Schema(example="Excessive vibration") String failure,
        @io.swagger.v3.oas.annotations.media.Schema(example="Bearing wear") String cause,
        @io.swagger.v3.oas.annotations.media.Schema(example="Replace the bearing") String actionTaken,
        @PositiveOrZero(message = "{validation.positive-or-zero}")
        @io.swagger.v3.oas.annotations.media.Schema(example="30") Integer downtimeMinutes
) {
}
