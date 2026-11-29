package com.molinex.platform.production.domain.model.queries;
public record GetProductionProcessesQuery(Long batchId) {
    public GetProductionProcessesQuery {
        if (batchId != null && batchId <= 0)
            throw new IllegalArgumentException("validation.production-batch-id.positive");
    }
}
