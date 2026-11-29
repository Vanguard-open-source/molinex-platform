package com.molinex.platform.intelligence.application.internal.queryservices;
import com.molinex.platform.intelligence.application.queryservices.IntelligenceQueryService;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.queries.*;
import com.molinex.platform.intelligence.domain.model.readmodels.MaintenanceRecommendation;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class IntelligenceQueryServiceImpl implements IntelligenceQueryService {
    private final OperationalReadingRepository readings;
    private final OperationalAnomalyRepository anomalies;
    private final AlertRepository alerts;
    public List<OperationalReading> handle(GetOperationalReadingsQuery q) {
        return readings.findAll().stream().filter(r -> q.machineId() == null || r.getMachineId().value().equals(q.machineId())).toList();
    }
    public List<OperationalAnomaly> handle(GetOperationalAnomaliesQuery q) {
        var readingIndex = readings.findAll().stream().collect(Collectors.toMap(OperationalReading::getId, Function.identity()));
        return anomalies.findAll().stream().filter(a -> q.status() == null || a.getStatus() == q.status())
                .filter(a -> q.machineId() == null || readingIndex.get(a.getReadingId()).getMachineId().value().equals(q.machineId())).toList();
    }
    public List<Alert> handle(GetAlertsQuery q) {
        var anomalyIds = handle(new GetOperationalAnomaliesQuery(q.machineId(), null)).stream().map(OperationalAnomaly::getId).collect(Collectors.toSet());
        return alerts.findAll().stream().filter(a -> anomalyIds.contains(a.getAnomalyId()))
                .filter(a -> q.status() == null || a.getStatus() == q.status()).toList();
    }
    public List<MaintenanceRecommendation> handle(GetMaintenanceRecommendationsQuery q) {
        var readingIndex = readings.findAll().stream().collect(Collectors.toMap(OperationalReading::getId, Function.identity()));
        return handle(new GetOperationalAnomaliesQuery(q.machineId(), null)).stream()
                .filter(a -> a.getStatus() != AnomalyStatus.RESOLVED)
                .map(a -> new MaintenanceRecommendation(readingIndex.get(a.getReadingId()).getMachineId().value(), a.getId().value(),
                        a.getMeasurement().variable().value(), a.getRule().recommendation(), a.getRule().priority())).toList();
    }
    public Optional<OperationalReading> handle(GetOperationalReadingByIdQuery q) { return readings.findById(new OperationalReadingId(q.id())); }
    public Optional<OperationalAnomaly> handle(GetOperationalAnomalyByIdQuery q) { return anomalies.findById(new OperationalAnomalyId(q.id())); }
    public Optional<Alert> handle(GetAlertByIdQuery q) { return alerts.findById(new AlertId(q.id())); }
}