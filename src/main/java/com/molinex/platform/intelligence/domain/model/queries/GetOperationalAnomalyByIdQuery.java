package com.molinex.platform.intelligence.domain.model.queries;
public record GetOperationalAnomalyByIdQuery(Long id) {
    public GetOperationalAnomalyByIdQuery { if (id == null || id <= 0) throw new IllegalArgumentException("validation.operational-anomaly-id.positive"); }
}
