package com.molinex.platform.intelligence.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalAnomaly;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.OperationalAnomalyRepository;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalAnomalyPersistenceEntity;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories.*;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers.OperationalAnomalyPersistenceAssembler;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Repository @RequiredArgsConstructor @Transactional
public class OperationalAnomalyRepositoryImpl implements OperationalAnomalyRepository {
    private final OperationalAnomalyPersistenceRepository persistence;
    private final DomainEventPublisher events;
    private final OperationalReadingPersistenceRepository readingPersistence;
    public OperationalAnomaly save(OperationalAnomaly aggregate) {
        boolean isNew = aggregate.getId() == null;
        var entity = isNew ? new OperationalAnomalyPersistenceEntity() : persistence.findById(aggregate.getId().value()).orElseThrow();
        OperationalAnomalyPersistenceAssembler.copy(aggregate, entity);
        entity.setReading(readingPersistence.getReferenceById(aggregate.getReadingId().value()));
        entity = persistence.saveAndFlush(entity);
        aggregate.assignId(new OperationalAnomalyId(entity.getId()));
        if (isNew) aggregate.onCreated();
        events.publishAndClearEvents(aggregate);
        return aggregate;
    }
    public Optional<OperationalAnomaly> findById(OperationalAnomalyId id) { return persistence.findById(id.value()).map(OperationalAnomalyPersistenceAssembler::toDomain); }
    public List<OperationalAnomaly> findAll() { return persistence.findAll(org.springframework.data.domain.Sort.by("id")).stream().map(OperationalAnomalyPersistenceAssembler::toDomain).toList(); }
    public java.util.Optional<OperationalAnomaly> findByReadingId(OperationalReadingId id) { return persistence.findByReading_Id(id.value()).map(OperationalAnomalyPersistenceAssembler::toDomain); }
}
