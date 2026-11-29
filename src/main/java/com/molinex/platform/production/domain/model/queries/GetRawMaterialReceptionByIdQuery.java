package com.molinex.platform.production.domain.model.queries;
public record GetRawMaterialReceptionByIdQuery(long id) {
    public GetRawMaterialReceptionByIdQuery {
        if (id <= 0) throw new IllegalArgumentException("validation.raw-material-reception-id.positive");
    }
}
