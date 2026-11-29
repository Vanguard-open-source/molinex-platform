package com.molinex.platform.reporting.domain.model.queries;
public record GenerateProductionReportQuery(java.time.LocalDate start, java.time.LocalDate end) { public GenerateProductionReportQuery { new com.molinex.platform.reporting.domain.model.valueobjects.DateRange(start,end); } }
