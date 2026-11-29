package com.molinex.platform.assets.domain.model.valueobjects;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

public record CorrectiveMaintenanceDetails(
        String failure,
        String cause,
        String actionTaken,
        Integer downtimeMinutes
) {
    public CorrectiveMaintenanceDetails {
        if (actionTaken != null && actionTaken.length() > 2000)
            throw new IllegalArgumentException("validation.corrective-maintenance.action-taken.length");
        if (cause != null && cause.length() > 2000)
            throw new IllegalArgumentException("validation.corrective-maintenance.cause.length");
        if (failure != null && failure.length() > 2000)
            throw new IllegalArgumentException("validation.corrective-maintenance.failure.length");
        if (failure == null || failure.isBlank() || actionTaken == null || actionTaken.isBlank())
            throw new IllegalArgumentException("validation.corrective-maintenance.failure-and-action.required");
        if (downtimeMinutes != null && downtimeMinutes < 0)
            throw new IllegalArgumentException("validation.corrective-maintenance.downtime.non-negative");
    }
}
