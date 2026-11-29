package com.molinex.platform.reporting.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.reporting.domain.repositories.ReportingProjectionRepository;
import com.molinex.platform.reporting.domain.model.projections.MetricProjection;
import com.molinex.platform.reporting.domain.model.valueobjects.DateRange;
import com.molinex.platform.reporting.infrastructure.persistence.jpa.entities.MetricProjectionPersistenceEntity;
import com.molinex.platform.reporting.infrastructure.persistence.jpa.repositories.MetricProjectionPersistenceRepository;
import com.molinex.platform.reporting.infrastructure.persistence.jpa.assemblers.MetricProjectionPersistenceAssembler;
import lombok.RequiredArgsConstructor;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
@Repository @RequiredArgsConstructor @Transactional
public class ReportingProjectionRepositoryImpl implements ReportingProjectionRepository {
    private final MetricProjectionPersistenceRepository persistence;
    private final CurrentMillProvider currentMill;
    public void upsert(MetricProjection p) {
        currentMill.requireMillId();
        var existing=persistence.findBySourceContextAndSourceAggregateIdAndMetricName(p.sourceContext(),p.sourceAggregateId(),p.metric().name().value());
        var timestamp = databasePrecision(p.lastEventAt());
        if (existing.isPresent()) {
            var stored = existing.get();
            var storedTimestamp = databasePrecision(stored.getLastEventAt());
            if (timestamp.isBefore(storedTimestamp)) return;
            if (timestamp.equals(storedTimestamp) && sameSnapshot(p, stored)) return;
        }
        var entity=existing.orElseGet(MetricProjectionPersistenceEntity::new);
        MetricProjectionPersistenceAssembler.copy(p,entity);
        entity.setLastEventAt(timestamp);
        persistence.saveAndFlush(entity);
    }

    /** Canonical precision avoids treating a timestamp rounded by the database as a newer event. */
    private static Instant databasePrecision(Instant timestamp) {
        var micros = timestamp.truncatedTo(ChronoUnit.MICROS);
        return timestamp.getNano() % 1000 >= 500 ? micros.plusNanos(1000) : micros;
    }

    private static boolean sameSnapshot(MetricProjection incoming, MetricProjectionPersistenceEntity stored) {
        return incoming.category() == stored.getCategory()
                && incoming.metric().value().compareTo(stored.getMetricValue()) == 0
                && incoming.metric().unit().equals(stored.getUnit())
                && databasePrecision(incoming.metric().measuredAt()).equals(databasePrecision(stored.getMeasuredAt()))
                && incoming.dimensions().equals(stored.getDimensions());
    }
    @Transactional(readOnly=true)
    public List<MetricProjection> findMetrics(DateRange p) {
        currentMill.requireMillId();
        return persistence.findByMeasuredAtGreaterThanEqualAndMeasuredAtLessThanOrderByMeasuredAtAscIdAsc(p.fromInclusive(),p.toExclusive())
                .stream().map(MetricProjectionPersistenceAssembler::toDomain).toList();
    }
}
