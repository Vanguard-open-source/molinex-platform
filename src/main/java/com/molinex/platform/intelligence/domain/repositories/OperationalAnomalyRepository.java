package com.molinex.platform.intelligence.domain.repositories;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalAnomaly;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import java.util.List;
import java.util.Optional;
public interface OperationalAnomalyRepository {
    OperationalAnomaly save(OperationalAnomaly aggregate);
    Optional<OperationalAnomaly> findById(OperationalAnomalyId id);
    List<OperationalAnomaly> findAll();
    Optional<OperationalAnomaly> findByReadingId(OperationalReadingId readingId);
}

