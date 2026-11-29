package com.molinex.platform.intelligence.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.repositories.AlertRepository;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.AlertPersistenceEntity;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.repositories.*;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers.AlertPersistenceAssembler;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Repository @RequiredArgsConstructor @Transactional
public class AlertRepositoryImpl implements AlertRepository {
    private final AlertPersistenceRepository persistence;
    private final DomainEventPublisher events;
    private final OperationalAnomalyPersistenceRepository anomalyPersistence;
    public Alert save(Alert aggregate) {
        boolean isNew = aggregate.getId() == null;
        var entity = isNew ? new AlertPersistenceEntity() : persistence.findById(aggregate.getId().value()).orElseThrow();
        AlertPersistenceAssembler.copy(aggregate, entity);
        entity.setAnomaly(anomalyPersistence.getReferenceById(aggregate.getAnomalyId().value()));
        entity = persistence.saveAndFlush(entity);
        aggregate.assignId(new AlertId(entity.getId()));
        if (isNew) aggregate.onCreated();
        events.publishAndClearEvents(aggregate);
        return aggregate;
    }
    public Optional<Alert> findById(AlertId id) { return persistence.findById(id.value()).map(AlertPersistenceAssembler::toDomain); }
    public List<Alert> findAll() { return persistence.findAll(org.springframework.data.domain.Sort.by("id")).stream().map(AlertPersistenceAssembler::toDomain).toList(); }
    public java.util.Optional<Alert> findByAnomalyId(OperationalAnomalyId id) { return persistence.findByAnomaly_Id(id.value()).map(AlertPersistenceAssembler::toDomain); }
}
