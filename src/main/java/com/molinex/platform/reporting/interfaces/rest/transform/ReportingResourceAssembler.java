package com.molinex.platform.reporting.interfaces.rest.transform;
import com.molinex.platform.reporting.interfaces.rest.resources.*;
import com.molinex.platform.reporting.domain.model.readmodels.*;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
public final class ReportingResourceAssembler {
    private ReportingResourceAssembler() {}
    public static MetricResource toResource(MetricValue metric) { return new MetricResource(metric.name().value(),metric.value(),metric.unit()); }
    public static OperationalSummaryResource toResource(OperationalSummary summary) {
        return new OperationalSummaryResource(summary.period().start(),summary.period().end(),summary.metrics().stream().map(ReportingResourceAssembler::toResource).toList());
    }
    private static ReportRowResource row(ReportRow row) { return new ReportRowResource(row.dimensions(),row.metrics().stream().map(ReportingResourceAssembler::toResource).toList()); }
    public static ReportResource toResource(ProductionReport report) {
        return new ReportResource(report.period().start(),report.period().end(),report.rows().stream().map(ReportingResourceAssembler::row).toList());
    }
    public static ReportResource toResource(MaintenanceReport report) {
        return new ReportResource(report.period().start(),report.period().end(),report.rows().stream().map(ReportingResourceAssembler::row).toList());
    }
    public static OperationalTrendResource toResource(OperationalTrend trend) {
        return new OperationalTrendResource(trend.indicator().value(),trend.period().start(),trend.period().end(),trend.unit(),
                trend.points().stream().map(point -> new TrendPointResource(point.recordedAt(),point.value())).toList());
    }
}
