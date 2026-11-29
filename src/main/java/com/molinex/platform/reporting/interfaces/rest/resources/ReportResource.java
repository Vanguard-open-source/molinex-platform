package com.molinex.platform.reporting.interfaces.rest.resources;
public record ReportResource(java.time.LocalDate start, java.time.LocalDate end, java.util.List<ReportRowResource> rows) {}
