package com.molinex.platform.intelligence.domain.model.queries;
public record GetOperationalReadingByIdQuery(Long id) {
    public GetOperationalReadingByIdQuery { if (id == null || id <= 0) throw new IllegalArgumentException("validation.operational-reading-id.positive"); }
}
