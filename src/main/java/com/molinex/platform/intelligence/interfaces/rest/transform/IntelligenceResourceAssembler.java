package com.molinex.platform.intelligence.interfaces.rest.transform;
import com.molinex.platform.intelligence.interfaces.rest.resources.*;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.commands.RegisterOperationalReadingCommand;
import com.molinex.platform.intelligence.domain.model.readmodels.MaintenanceRecommendation;

public final class IntelligenceResourceAssembler {
    private IntelligenceResourceAssembler() {}
    public static RegisterOperationalReadingCommand toCommand(SensorReadingResource r) {
        return new RegisterOperationalReadingCommand(r.machineId(), r.variableName(), r.value(), r.unitSymbol(), r.recordedAt());
    }
    public static OperationalReadingResource toResource(OperationalReading d) {
        return new OperationalReadingResource(d.getId().value(), d.getMachineId().value(), d.getMeasurement().variable().value(),
                d.getMeasurement().value().value(), d.getMeasurement().unit().value(), d.getRecordedAt());
    }
    public static OperationalAnomalyResource toResource(OperationalAnomaly d) {
        return new OperationalAnomalyResource(d.getId().value(), d.getReadingId().value(), d.getMeasurement().variable().value(),
                d.getMeasurement().value().value(), d.getMeasurement().unit().value(), d.getRule().criterion().minimum().value(),
                d.getRule().criterion().maximum().value(), d.getDetectedAt(), d.getStatus(), d.getRule().priority(),
                d.getRule().recommendation());
    }
    public static AlertResource toResource(Alert d) {
        return new AlertResource(d.getId().value(), d.getAnomalyId().value(), d.getPriority(), d.getStatus(), d.getGeneratedAt());
    }
    public static MaintenanceRecommendationResource toResource(MaintenanceRecommendation d) {
        return new MaintenanceRecommendationResource(d.machineId(), d.anomalyId(), d.variableName(),
                d.suggestedAction(), d.priority());
    }
}
