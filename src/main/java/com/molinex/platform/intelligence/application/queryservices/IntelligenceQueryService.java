package com.molinex.platform.intelligence.application.queryservices;
import com.molinex.platform.intelligence.domain.model.aggregates.*;
import com.molinex.platform.intelligence.domain.model.queries.*;
import com.molinex.platform.intelligence.domain.model.readmodels.MaintenanceRecommendation;
import java.util.List;
import java.util.Optional;
public interface IntelligenceQueryService {
    List<OperationalReading> handle(GetOperationalReadingsQuery query);
    List<OperationalAnomaly> handle(GetOperationalAnomaliesQuery query);
    List<Alert> handle(GetAlertsQuery query);
    List<MaintenanceRecommendation> handle(GetMaintenanceRecommendationsQuery query);
    Optional<OperationalReading> handle(GetOperationalReadingByIdQuery query);
    Optional<OperationalAnomaly> handle(GetOperationalAnomalyByIdQuery query);
    Optional<Alert> handle(GetAlertByIdQuery query);
}
