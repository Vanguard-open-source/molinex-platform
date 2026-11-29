package com.molinex.platform.production.domain.model.valueobjects;

public record ProductionBatchId(Long value) {

    public ProductionBatchId {
        if (value == null || value <= 0) {
            throw new IllegalArgumentException("validation.production-batch-id.positive");
        }
    }
}
