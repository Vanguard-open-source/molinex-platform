package com.molinex.platform.reporting.domain.model.queries;
public record GetOperationalSummaryQuery(java.time.LocalDate start, java.time.LocalDate end) { public GetOperationalSummaryQuery { new com.molinex.platform.reporting.domain.model.valueobjects.DateRange(start,end); } }
