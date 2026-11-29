package com.molinex.platform.intelligence.application.internal.commandservices;
import com.molinex.platform.intelligence.application.commandservices.IntelligenceCommandService;
import com.molinex.platform.intelligence.application.outboundservices.*;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.commands.*;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.*;
import com.molinex.platform.intelligence.domain.services.AnomalyDetectionService;
import com.molinex.platform.shared.application.result.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.Instant;
import java.util.Optional;

@Service @RequiredArgsConstructor
public class IntelligenceCommandServiceImpl implements IntelligenceCommandService {
    private final OperationalReadingRepository readings;
    private final OperationalAnomalyRepository anomalies;
    private final AlertRepository alerts;
    private final MachineAvailabilityPort machines;
    private final EvaluationCriterionProvider criteria;
    private final AnomalyDetectionService detection = new AnomalyDetectionService();

    @Transactional
    public Result<OperationalReading, ApplicationError> handle(RegisterOperationalReadingCommand c) {
        OperationalReading reading;
        try {
            reading = new OperationalReading(null, new MachineId(c.machineId()),
                    new OperationalMeasurement(new VariableName(c.variableName()), new MeasurementValue(c.value()), new UnitSymbol(c.unitSymbol())), c.recordedAt());
            criteria.forMeasurement(reading.getMachineId(), reading.getMeasurement());
        } catch (IllegalArgumentException ex) { return invalid(ex.getMessage()); }
        if (!machines.exists(reading.getMachineId().value())) return Result.failure(ApplicationError.notFound("Machine", c.machineId().toString()));
        return Result.success(readings.save(reading));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Result<Optional<OperationalAnomaly>, ApplicationError> handle(DetectOperationalAnomalyCommand c) {
        var readingId = new OperationalReadingId(c.readingId());
        var existing = anomalies.findByReadingId(readingId);
        if (existing.isPresent()) return Result.success(existing);
        var reading = readings.findById(readingId);
        if (reading.isEmpty()) return Result.failure(ApplicationError.notFound("OperationalReading", c.readingId().toString()));
        var rule = criteria.forMeasurement(reading.get().getMachineId(), reading.get().getMeasurement());
        if (rule.isEmpty()) return Result.success(Optional.empty());
        return Result.success(detection.detect(reading.get(), rule.get()).map(anomalies::save));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Result<Optional<Alert>, ApplicationError> handle(GenerateOperationalAlertCommand c) {
        var anomalyId = new OperationalAnomalyId(c.anomalyId());
        var existing = alerts.findByAnomalyId(anomalyId);
        if (existing.isPresent()) return Result.success(existing);
        var anomaly = anomalies.findById(anomalyId);
        if (anomaly.isEmpty()) return Result.failure(ApplicationError.notFound("OperationalAnomaly", c.anomalyId().toString()));
        if (!anomaly.get().getRule().attentionRequired()) return Result.success(Optional.empty());
        return Result.success(Optional.of(alerts.save(new Alert(null, anomalyId, anomaly.get().getRule().priority(), Instant.now(), AlertStatus.OPEN))));
    }

    @Transactional
    public Result<OperationalAnomaly, ApplicationError> handle(AcknowledgeAnomalyCommand c) {
        var existing = anomalies.findById(new OperationalAnomalyId(c.anomalyId()));
        if (existing.isEmpty()) return Result.failure(ApplicationError.notFound("OperationalAnomaly", c.anomalyId().toString()));
        try { existing.get().acknowledge(); } catch (IllegalStateException ex) { return conflict(ex.getMessage()); }
        return Result.success(anomalies.save(existing.get()));
    }

    @Transactional
    public Result<OperationalAnomaly, ApplicationError> handle(ResolveAnomalyCommand c) {
        var existing = anomalies.findById(new OperationalAnomalyId(c.anomalyId()));
        if (existing.isEmpty()) return Result.failure(ApplicationError.notFound("OperationalAnomaly", c.anomalyId().toString()));
        try { existing.get().resolve(); } catch (IllegalStateException ex) { return conflict(ex.getMessage()); }
        return Result.success(anomalies.save(existing.get()));
    }

    @Transactional
    public Result<Alert, ApplicationError> handle(AttendAlertCommand c) {
        var existing = alerts.findById(new AlertId(c.alertId()));
        if (existing.isEmpty()) return Result.failure(ApplicationError.notFound("Alert", c.alertId().toString()));
        try { existing.get().attend(c.action()); } catch (IllegalStateException ex) { return conflict(ex.getMessage()); }
        return Result.success(alerts.save(existing.get()));
    }

    private <T> Result<T, ApplicationError> invalid(String reason) { return Result.failure(ApplicationError.validationError("reading", reason)); }
    private <T> Result<T, ApplicationError> conflict(String reason) { return Result.failure(ApplicationError.conflict("OperationalLifecycle", reason)); }
}
