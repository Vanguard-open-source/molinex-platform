package com.molinex.platform.intelligence.domain.model.queries;
public record GetMaintenanceRecommendationsQuery(Long machineId) { public GetMaintenanceRecommendationsQuery { if (machineId != null && machineId <= 0) throw new IllegalArgumentException("validation.machine-id.positive"); } }

