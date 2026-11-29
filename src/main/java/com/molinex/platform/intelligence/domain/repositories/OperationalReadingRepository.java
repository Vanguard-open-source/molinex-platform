package com.molinex.platform.intelligence.domain.repositories;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalReading;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import java.util.List;
import java.util.Optional;
public interface OperationalReadingRepository {
    OperationalReading save(OperationalReading aggregate);
    Optional<OperationalReading> findById(OperationalReadingId id);
    List<OperationalReading> findAll();
    
}

