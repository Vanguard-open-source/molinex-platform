package com.molinex.platform.intelligence.domain.model.queries;
public record GetAlertsQuery(Long machineId, com.molinex.platform.intelligence.domain.model.valueobjects.AlertStatus status) { public GetAlertsQuery { if (machineId != null && machineId <= 0) throw new IllegalArgumentException("validation.machine-id.positive"); } }

