package com.molinex.platform.assets.interfaces.rest.resources;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import com.molinex.platform.assets.domain.model.valueobjects.MaintenanceType;




public record MaintenanceRecordResource(
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long id,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long machineId,
        MaintenanceType type,
        @io.swagger.v3.oas.annotations.media.Schema(example="2026-11-27T10:00:00Z") Instant performedAt,
        @io.swagger.v3.oas.annotations.media.Schema(example="Preventive inspection") String description,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long responsiblePrincipalId,
        @io.swagger.v3.oas.annotations.media.Schema(example="Ana Perez") String responsibleDisplayName,
        @io.swagger.v3.oas.annotations.media.Schema(example="1") Long anomalyId,
        @io.swagger.v3.oas.annotations.media.Schema(example="Excessive vibration") String failure,
        @io.swagger.v3.oas.annotations.media.Schema(example="Bearing wear") String cause,
        @io.swagger.v3.oas.annotations.media.Schema(example="Replace the bearing") String actionTaken,
        @io.swagger.v3.oas.annotations.media.Schema(example="30") Integer downtimeMinutes
) {
}
