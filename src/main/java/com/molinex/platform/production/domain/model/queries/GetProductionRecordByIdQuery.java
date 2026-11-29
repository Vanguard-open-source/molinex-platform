package com.molinex.platform.production.domain.model.queries;
public record GetProductionRecordByIdQuery(long id) {
    public GetProductionRecordByIdQuery {
        if (id <= 0) throw new IllegalArgumentException("validation.production-record-id.positive");
    }
}
