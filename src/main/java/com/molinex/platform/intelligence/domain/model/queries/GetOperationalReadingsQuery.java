package com.molinex.platform.intelligence.domain.model.queries;
public record GetOperationalReadingsQuery(Long machineId) { public GetOperationalReadingsQuery { if (machineId != null && machineId <= 0) throw new IllegalArgumentException("validation.machine-id.positive"); } }

