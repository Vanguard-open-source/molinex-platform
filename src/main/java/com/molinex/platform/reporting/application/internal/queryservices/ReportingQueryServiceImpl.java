package com.molinex.platform.reporting.application.internal.queryservices;
import com.molinex.platform.reporting.application.queryservices.ReportingQueryService;
import com.molinex.platform.reporting.domain.model.queries.*;
import com.molinex.platform.reporting.domain.model.readmodels.*;
import com.molinex.platform.reporting.domain.model.valueobjects.*;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.repositories.ReportingProjectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ReportingQueryServiceImpl implements ReportingQueryService {
    private final ReportingProjectionRepository projections;

    public ReportingQueryServiceImpl(ReportingProjectionRepository projections) {
        this.projections = projections;
    }

    public OperationalSummary handle(GetOperationalSummaryQuery q) {
        var period = new DateRange(q.start(),q.end());
        var groups = projections.findMetrics(period).stream().collect(Collectors.groupingBy(p -> p.metric().name().value()+":"+p.metric().unit(), TreeMap::new, Collectors.toList()));
        var metrics = groups.values().stream().map(values -> {
            var first = values.getFirst().metric();
            var total = values.stream().map(p -> p.metric().value()).reduce(BigDecimal.ZERO,BigDecimal::add);
            if (!"SUM".equals(values.getFirst().dimensions().getOrDefault("aggregation","SUM")))
                total=total.divide(BigDecimal.valueOf(values.size()),4,RoundingMode.HALF_UP);
            var latest = values.stream().map(p -> p.metric().measuredAt()).max(Comparator.naturalOrder()).orElseThrow();
            return new MetricValue(first.name(),total,first.unit(),latest);
        }).toList();
        return new OperationalSummary(period, metrics);
    }
    public ProductionReport handle(GenerateProductionReportQuery q) {
        var period = new DateRange(q.start(),q.end());
        return new ProductionReport(period, rows(projections.findMetrics(period).stream()
                .filter(p -> p.category()==ReportCategory.PRODUCTION || p.category()==ReportCategory.QUALITY).toList()));
    }
    public MaintenanceReport handle(GenerateMaintenanceReportQuery q) {
        var period = new DateRange(q.start(),q.end());
        return new MaintenanceReport(period, rows(projections.findMetrics(period).stream()
                .filter(p -> p.category()==ReportCategory.MAINTENANCE).toList()));
    }
    public OperationalTrend handle(GetOperationalTrendQuery q) {
        var period=new DateRange(q.start(),q.end());
        var values=projections.findMetrics(period).stream().filter(p -> p.metric().name().value().equals(q.indicator()))
                .filter(p -> q.unit()==null || p.metric().unit().equals(q.unit())).toList();
        var units=values.stream().map(p -> p.metric().unit()).distinct().toList();
        if(units.size()>1) throw new IllegalArgumentException("validation.reporting-trend.unit.required");
        var points=values.stream().map(p -> new TrendPoint(p.metric().measuredAt(),p.metric().value()))
                .sorted(Comparator.comparing(TrendPoint::recordedAt)).toList();
        return new OperationalTrend(new MetricName(q.indicator()),period,units.isEmpty() ? q.unit() : units.getFirst(),points);
    }
    private List<ReportRow> rows(List<MetricProjection> metrics) {
        var groups=metrics.stream().collect(Collectors.groupingBy(p -> p.sourceContext()+":"+p.sourceAggregateId(), TreeMap::new,Collectors.toList()));
        return groups.values().stream().map(group -> {
            var first=group.getFirst();
            var dimensions=new TreeMap<>(first.dimensions());
            dimensions.remove("aggregation");
            dimensions.put("sourceContext",first.sourceContext());
            dimensions.put("sourceAggregateId",first.sourceAggregateId().toString());
            return new ReportRow(dimensions,group.stream().map(MetricProjection::metric).toList());
        }).toList();
    }
}
