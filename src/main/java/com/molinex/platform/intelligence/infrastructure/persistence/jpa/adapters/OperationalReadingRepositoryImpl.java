package com.molinex.platform.intelligence.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.intelligence.domain.model.aggregates.OperationalReading;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.OperationalReadingRepository;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.OperationalReadingPersistenceEntity;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories.*;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers.OperationalReadingPersistenceAssembler;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Repository @RequiredArgsConstructor @Transactional
public class OperationalReadingRepositoryImpl implements OperationalReadingRepository {
    private final OperationalReadingPersistenceRepository persistence;
    private final DomainEventPublisher events;
    
    public OperationalReading save(OperationalReading aggregate) {
        boolean isNew = aggregate.getId() == null;
        var entity = isNew ? new OperationalReadingPersistenceEntity() : persistence.findById(aggregate.getId().value()).orElseThrow();
        OperationalReadingPersistenceAssembler.copy(aggregate, entity);
        
        entity = persistence.saveAndFlush(entity);
        aggregate.assignId(new OperationalReadingId(entity.getId()));
        if (isNew) aggregate.onCreated();
        events.publishAndClearEvents(aggregate);
        return aggregate;
    }
    public Optional<OperationalReading> findById(OperationalReadingId id) { return persistence.findById(id.value()).map(OperationalReadingPersistenceAssembler::toDomain); }
    public List<OperationalReading> findAll() { return persistence.findAll(org.springframework.data.domain.Sort.by("id")).stream().map(OperationalReadingPersistenceAssembler::toDomain).toList(); }
    
}
