package com.molinex.platform.production.domain.model.valueobjects;

import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;

import java.time.Instant;

public record ProductionDetails(
        String processName, Weight processedWeight, Instant startedAt, Instant finishedAt, ProductionStatus status
) {
    public ProductionDetails {
        if (processName == null || processName.isBlank() || processName.length() > 120) {
            throw new IllegalArgumentException("validation.production-details.process-name.invalid");
        }
        if (processedWeight == null || processedWeight.value().signum() <= 0) {
            throw new IllegalArgumentException("validation.production-details.weight.positive");
        }
        if (startedAt == null || status == null) {
            throw new IllegalArgumentException("validation.production-details.start-and-status.required");
        }
        if (finishedAt != null && finishedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("validation.production-details.period.order");
        }
        if (status == ProductionStatus.COMPLETED && finishedAt == null) {
            throw new IllegalArgumentException("validation.production-details.finished-at.required");
        }
    }
}
