package com.molinex.platform.intelligence.application.commandservices;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.commands.*;
import com.molinex.platform.shared.application.result.*;
import java.util.Optional;
public interface IntelligenceCommandService {
    Result<OperationalReading, ApplicationError> handle(RegisterOperationalReadingCommand command);
    Result<Optional<OperationalAnomaly>, ApplicationError> handle(DetectOperationalAnomalyCommand command);
    Result<Optional<Alert>, ApplicationError> handle(GenerateOperationalAlertCommand command);
    Result<OperationalAnomaly, ApplicationError> handle(AcknowledgeAnomalyCommand command);
    Result<OperationalAnomaly, ApplicationError> handle(ResolveAnomalyCommand command);
    Result<Alert, ApplicationError> handle(AttendAlertCommand command);
}

