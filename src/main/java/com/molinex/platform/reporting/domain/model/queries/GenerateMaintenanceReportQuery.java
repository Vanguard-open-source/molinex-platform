package com.molinex.platform.reporting.domain.model.queries;
public record GenerateMaintenanceReportQuery(java.time.LocalDate start, java.time.LocalDate end) { public GenerateMaintenanceReportQuery { new com.molinex.platform.reporting.domain.model.valueobjects.DateRange(start,end); } }
