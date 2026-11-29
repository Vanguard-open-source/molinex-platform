package com.molinex.platform.reporting.application.queryservices;
import com.molinex.platform.reporting.domain.model.queries.*;
import com.molinex.platform.reporting.domain.model.readmodels.*;
public interface ReportingQueryService {
    OperationalSummary handle(GetOperationalSummaryQuery query);
    ProductionReport handle(GenerateProductionReportQuery query);
    MaintenanceReport handle(GenerateMaintenanceReportQuery query);
    OperationalTrend handle(GetOperationalTrendQuery query);
}
