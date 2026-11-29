package com.molinex.platform.reporting.infrastructure.persistence.jpa.repositories;
import com.molinex.platform.reporting.infrastructure.persistence.jpa.entities.MetricProjectionPersistenceEntity;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
public interface MetricProjectionPersistenceRepository extends JpaRepository<MetricProjectionPersistenceEntity,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MetricProjectionPersistenceEntity> findBySourceContextAndSourceAggregateIdAndMetricName(String context,Long aggregate,String name);
    List<MetricProjectionPersistenceEntity> findByMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtAscIdAsc(Instant from,Instant to);
}
