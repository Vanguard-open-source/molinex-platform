package com.molinex.platform.production.application.internal.eventhandlers;
import com.molinex.platform.production.domain.model.events.*;
import com.molinex.platform.production.domain.model.aggregates.ProductionRecord;
import com.molinex.platform.production.domain.model.valueobjects.ProductionRecordId;
import com.molinex.platform.production.domain.repositories.ProductionRecordRepository;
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
public class ProductionMetricsEventHandler {
    private final ProductionRecordRepository records;
    private final ApplicationEventPublisher events;
    private final CurrentMillProvider currentMill;
    private final MillDirectory mills;
    private final MillScope scopes;
    private final TransactionTemplate transactions;
    @Value("${molinex.reporting.rebuild-on-startup:false}") private boolean rebuild;
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(ProductionInformationRecorded e) { records.findById(new ProductionRecordId(e.id())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(ProductionInformationUpdated e) { records.findById(new ProductionRecordId(e.id())).ifPresent(this::publish); }
    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        if (rebuild) for (long millId : mills.activeMillIds())
            scopes.run(millId, () -> transactions.executeWithoutResult(status -> { records.findHistory(null,null).forEach(this::publish); }));
    }
    private void publish(ProductionRecord r) {
        var dimensions=Map.of("batchId",r.batchId().value().toString(),"processName",r.details().processName(),"status",r.details().status().name(),"aggregation","SUM");
        emit(r,"production-record-count",BigDecimal.ONE,"count",dimensions);
        emit(r,"processed-weight",r.details().processedWeight().inKilograms(),"kg",dimensions);
    }
    private void emit(ProductionRecord r,String name,BigDecimal value,String unit,Map<String,String> dimensions) {
        events.publishEvent(new PublishedMetricEvent("production.records",r.id().value(),"PRODUCTION",name,value,unit,r.recordedAt(),Instant.now(),2,dimensions,currentMill.requireMillId()));
    }
}
