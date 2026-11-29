package com.molinex.platform.intelligence.domain.repositories;
import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import java.util.List;
import java.util.Optional;
public interface AlertRepository {
    Alert save(Alert aggregate);
    Optional<Alert> findById(AlertId id);
    List<Alert> findAll();
    Optional<Alert> findByAnomalyId(OperationalAnomalyId anomalyId);
}

