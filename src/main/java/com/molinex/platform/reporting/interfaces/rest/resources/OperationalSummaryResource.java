package com.molinex.platform.reporting.interfaces.rest.resources;
public record OperationalSummaryResource(java.time.LocalDate start, java.time.LocalDate end, java.util.List<MetricResource> metrics) {}
