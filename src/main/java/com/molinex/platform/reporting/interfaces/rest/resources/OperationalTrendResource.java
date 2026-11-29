package com.molinex.platform.reporting.interfaces.rest.resources;
public record OperationalTrendResource(String indicator, java.time.LocalDate start, java.time.LocalDate end, String unit, java.util.List<TrendPointResource> points) {}
