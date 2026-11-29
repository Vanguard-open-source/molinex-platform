package com.molinex.platform.intelligence.application.internal.eventhandlers;
import com.molinex.platform.intelligence.domain.model.events.*;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.*;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
import com.molinex.platform.shared.application.tenancy.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.*;
import lombok.RequiredArgsConstructor;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
@Component @RequiredArgsConstructor
public class IntelligenceMetricsEventHandler {
    private final OperationalReadingRepository readings;
    private final OperationalAnomalyRepository anomalies;
    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;
    private final CurrentMillProvider currentMill;
    private final MillDirectory mills;
    private final MillScope scopes;
    private final TransactionTemplate transactions;
    @Value("${molinex.reporting.rebuild-on-startup:false}") private boolean rebuild;
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(OperationalReadingRecorded e) { readings.findById(new OperationalReadingId(e.readingId())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(OperationalAnomalyDetected e) { anomalies.findById(new OperationalAnomalyId(e.anomalyId())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(OperationalAlertGenerated e) { alerts.findById(new AlertId(e.alertId())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(OperationalAnomalyStatusChanged e) { anomalies.findById(new OperationalAnomalyId(e.anomalyId())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(OperationalAlertStatusChanged e) { alerts.findById(new AlertId(e.alertId())).ifPresent(this::publish); }
    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        if (rebuild) for (long millId : mills.activeMillIds())
            scopes.run(millId, () -> transactions.executeWithoutResult(status -> { readings.findAll().forEach(this::publish); anomalies.findAll().forEach(this::publish); alerts.findAll().forEach(this::publish); }));
    }
    private void publish(OperationalReading r) {
        var dimensions=Map.of("machineId",r.getMachineId().value().toString(),"aggregation","MEAN");
        emit("intelligence.readings",r.getId().value(),r.getMeasurement().variable().value(),r.getMeasurement().value().value(),r.getMeasurement().unit().value(),r.getRecordedAt(),dimensions);
        emit("intelligence.readings",r.getId().value(),"operational-reading-count",BigDecimal.ONE,"count",r.getRecordedAt(),
                Map.of("machineId",r.getMachineId().value().toString(),"aggregation","SUM"));
    }
    private void publish(OperationalAnomaly a) {
        var reading=readings.findById(a.getReadingId()).orElseThrow();
        var dimensions=Map.of("machineId",reading.getMachineId().value().toString(),"readingId",a.getReadingId().value().toString(),"status",a.getStatus().name(),"aggregation","SUM");
        emit("intelligence.anomalies",a.getId().value(),"anomaly-count",BigDecimal.ONE,"count",a.getDetectedAt(),dimensions);
        emit("intelligence.anomalies",a.getId().value(),"unresolved-anomaly-count",a.getStatus()==AnomalyStatus.RESOLVED ? BigDecimal.ZERO : BigDecimal.ONE,"count",a.getDetectedAt(),dimensions);
    }
    private void publish(Alert a) {
        var anomaly=anomalies.findById(a.getAnomalyId()).orElseThrow();
        var reading=readings.findById(anomaly.getReadingId()).orElseThrow();
        var dimensions=Map.of("machineId",reading.getMachineId().value().toString(),"anomalyId",a.getAnomalyId().value().toString(),
                "priority",a.getPriority().name(),"status",a.getStatus().name(),"aggregation","SUM");
        emit("intelligence.alerts",a.getId().value(),"alert-count",BigDecimal.ONE,"count",a.getGeneratedAt(),dimensions);
        emit("intelligence.alerts",a.getId().value(),"open-alert-count",a.getStatus()==AlertStatus.CLOSED ? BigDecimal.ZERO : BigDecimal.ONE,"count",a.getGeneratedAt(),dimensions);
    }
    private void emit(String context,Long id,String name,BigDecimal value,String unit,Instant at,Map<String,String> dimensions) {
        events.publishEvent(new PublishedMetricEvent(context,id,"OPERATIONAL",name,value,unit,at,Instant.now(),2,dimensions,currentMill.requireMillId()));
    }
}
