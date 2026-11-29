package com.molinex.platform.reporting.domain.model.readmodels;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
public record ProductionReport(DateRange period, java.util.List<ReportRow> rows) { public ProductionReport { rows=java.util.List.copyOf(rows); } }
