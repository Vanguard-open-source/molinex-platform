package com.molinex.platform.assets.application.internal.eventhandlers;
import com.molinex.platform.assets.domain.model.events.*;
import com.molinex.platform.assets.domain.model.aggregates.MaintenanceRecord;
import com.molinex.platform.assets.domain.model.valueobjects.MaintenanceRecordId;
import com.molinex.platform.assets.domain.repositories.MaintenanceRecordRepository;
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
import java.util.Map;
@Component @RequiredArgsConstructor
public class MaintenanceMetricsEventHandler {
    private final MaintenanceRecordRepository records;
    private final ApplicationEventPublisher events;
    private final CurrentMillProvider currentMill;
    private final MillDirectory mills;
    private final MillScope scopes;
    private final TransactionTemplate transactions;
    @Value("${molinex.reporting.rebuild-on-startup:false}") private boolean rebuild;
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(PreventiveMaintenanceRecorded e) { records.findById(new MaintenanceRecordId(e.id())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(CorrectiveMaintenanceRecorded e) { records.findById(new MaintenanceRecordId(e.id())).ifPresent(this::publish); }
    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        if (rebuild) for (long millId : mills.activeMillIds())
            scopes.run(millId, () -> transactions.executeWithoutResult(status -> { records.findAll().forEach(this::publish); }));
    }
    private void publish(MaintenanceRecord r) {
        var dimensions=new java.util.HashMap<String,String>();
        dimensions.put("machineId",r.getMachineId().value().toString()); dimensions.put("maintenanceType",r.getType().name());
        dimensions.put("description",r.getDescription().value());dimensions.put("aggregation","SUM");
        emit(r,"maintenance-count",BigDecimal.ONE,"count",dimensions);
        int downtime=r.getCorrectiveDetails()==null || r.getCorrectiveDetails().downtimeMinutes()==null ? 0 : r.getCorrectiveDetails().downtimeMinutes();
        emit(r,"downtime-minutes",BigDecimal.valueOf(downtime),"min",dimensions);
    }
    private void emit(MaintenanceRecord r,String name,BigDecimal value,String unit,Map<String,String> dimensions) {
        events.publishEvent(new PublishedMetricEvent("assets.maintenance",r.getId().value(),"MAINTENANCE",name,value,unit,r.getPerformedAt(),Instant.now(),2,dimensions,currentMill.requireMillId()));
    }
}
