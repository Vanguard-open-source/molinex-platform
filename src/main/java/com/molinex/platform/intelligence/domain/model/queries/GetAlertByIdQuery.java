package com.molinex.platform.intelligence.domain.model.queries;
public record GetAlertByIdQuery(Long id) {
    public GetAlertByIdQuery { if (id == null || id <= 0) throw new IllegalArgumentException("validation.alert-id.positive"); }
}
