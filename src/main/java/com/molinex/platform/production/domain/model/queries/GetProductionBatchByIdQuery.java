package com.molinex.platform.production.domain.model.queries;
public record GetProductionBatchByIdQuery(long id) {
    public GetProductionBatchByIdQuery {
        if (id <= 0) throw new IllegalArgumentException("validation.production-batch-id.positive");
    }
}
