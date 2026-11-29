package com.molinex.platform.quality.application.internal.eventhandlers;
import com.molinex.platform.quality.domain.model.events.*;
import com.molinex.platform.quality.domain.model.aggregates.*;
import com.molinex.platform.quality.domain.model.valueobjects.*;
import com.molinex.platform.quality.domain.repositories.*;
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
public class QualityMetricsEventHandler {
    private final QualityAssessmentRepository assessments;
    private final WasteRecordRepository wastes;
    private final ApplicationEventPublisher events;
    private final CurrentMillProvider currentMill;
    private final MillDirectory mills;
    private final MillScope scopes;
    private final TransactionTemplate transactions;
    @Value("${molinex.reporting.rebuild-on-startup:false}") private boolean rebuild;
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(QualityResultsRecorded e) { assessments.findById(new QualityAssessmentId(e.id())).ifPresent(this::publish); }
    @TransactionalEventListener(phase=TransactionPhase.BEFORE_COMMIT)
    public void on(ProductionWasteRecorded e) { wastes.findById(new WasteRecordId(e.id())).ifPresent(this::publish); }
    @EventListener(ApplicationReadyEvent.class)
    public void rebuild() {
        if (rebuild) for (long millId : mills.activeMillIds())
            scopes.run(millId, () -> transactions.executeWithoutResult(status -> { assessments.findAll().forEach(this::publish); wastes.findAll().forEach(this::publish); }));
    }
    private void publish(QualityAssessment r) {
        var dimensions=Map.of("productionRecordId",r.getProductionRecordId().value().toString(),"aggregation","MEAN");
        for(var m:r.getMeasurements()) emit("quality.assessments",r.getId().value().longValue(),"quality."+m.indicator().name().toLowerCase(Locale.ROOT).replace('_','-'),m.value().value(),"%",r.getAssessedAt(),dimensions);
        var deviations=r.getMeasurements().stream().filter(QualityMeasurement::isOutsideExpectedRange).count();
        emit("quality.assessments",r.getId().value().longValue(),"quality-deviation-count",BigDecimal.valueOf(deviations),"count",r.getAssessedAt(),
                Map.of("productionRecordId",r.getProductionRecordId().value().toString(),"aggregation","SUM"));
    }
    private void publish(WasteRecord r) {
        var dimensions=Map.of("productionRecordId",r.getProductionRecordId().value().toString(),"aggregation","SUM");
        emit("quality.waste",r.getId().value().longValue(),"waste-weight",r.getQuantity().inKilograms(),"kg",r.getRecordedAt(),dimensions);
        if(r.getBaseWeight()!=null) emit("quality.waste",r.getId().value().longValue(),"waste-base-weight",r.getBaseWeight().inKilograms(),"kg",r.getRecordedAt(),dimensions);
        if(r.getPercentage()!=null) emit("quality.waste",r.getId().value().longValue(),"waste-percentage",r.getPercentage().value(),"%",r.getRecordedAt(),
                Map.of("productionRecordId",r.getProductionRecordId().value().toString(),"aggregation","MEAN"));
    }
    private void emit(String context,Long id,String name,BigDecimal value,String unit,Instant at,Map<String,String> dimensions) {
        events.publishEvent(new PublishedMetricEvent(context,id,"QUALITY",name,value,unit,at,Instant.now(),2,dimensions,currentMill.requireMillId()));
    }
}
