package com.molinex.platform.intelligence.application.outboundservices;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import java.util.Optional;
public interface EvaluationCriterionProvider {
    Optional<EvaluationRule> forMeasurement(MachineId machineId, OperationalMeasurement measurement);
}

