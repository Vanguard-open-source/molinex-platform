package com.molinex.platform.reporting.domain.model.readmodels;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
public record MaintenanceReport(DateRange period, java.util.List<ReportRow> rows) { public MaintenanceReport { rows=java.util.List.copyOf(rows); } }
