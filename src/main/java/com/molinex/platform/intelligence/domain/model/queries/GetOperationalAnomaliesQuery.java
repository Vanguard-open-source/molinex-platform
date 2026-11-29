package com.molinex.platform.intelligence.domain.model.queries;
public record GetOperationalAnomaliesQuery(Long machineId, com.molinex.platform.intelligence.domain.model.valueobjects.AnomalyStatus status) { public GetOperationalAnomaliesQuery { if (machineId != null && machineId <= 0) throw new IllegalArgumentException("validation.machine-id.positive"); } }

