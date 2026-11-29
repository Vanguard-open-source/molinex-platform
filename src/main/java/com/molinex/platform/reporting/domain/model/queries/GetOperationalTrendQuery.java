package com.molinex.platform.reporting.domain.model.queries;
public record GetOperationalTrendQuery(String indicator, java.time.LocalDate start, java.time.LocalDate end, String unit) { public GetOperationalTrendQuery { new com.molinex.platform.reporting.domain.model.valueobjects.DateRange(start,end); new com.molinex.platform.reporting.domain.model.valueobjects.MetricName(indicator); } }
