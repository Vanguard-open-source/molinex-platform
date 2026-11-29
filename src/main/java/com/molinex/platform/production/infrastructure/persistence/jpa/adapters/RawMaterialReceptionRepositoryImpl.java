package com.molinex.platform.production.infrastructure.persistence.jpa.adapters;

import com.molinex.platform.production.domain.model.aggregates.RawMaterialReception;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;
import com.molinex.platform.production.domain.repositories.RawMaterialReceptionRepository;
import com.molinex.platform.production.infrastructure.persistence.jpa.assemblers.RawMaterialReceptionPersistenceAssembler;
import com.molinex.platform.production.infrastructure.persistence.jpa.entities.RawMaterialReceptionPersistenceEntity;
import com.molinex.platform.production.infrastructure.persistence.jpa.repositories.RawMaterialReceptionPersistenceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;

import java.util.List;
import java.util.Optional;

@Repository
public class RawMaterialReceptionRepositoryImpl implements RawMaterialReceptionRepository {

    private final DomainEventPublisher events;
    private final RawMaterialReceptionPersistenceRepository persistence;

    public RawMaterialReceptionRepositoryImpl(RawMaterialReceptionPersistenceRepository persistence, DomainEventPublisher events) {
        this.events = events;
        this.persistence = persistence;
    }

    @Override
    public boolean existsById(RawMaterialReceptionId id) {
        return persistence.existsById(id.value());
    }

    @Override
    @Transactional
    public RawMaterialReception save(RawMaterialReception reception) {
        boolean isNew = reception.getId() == null;
        var entity = isNew ? new RawMaterialReceptionPersistenceEntity()
                : persistence.findById(reception.getId().value()).orElseThrow();
        RawMaterialReceptionPersistenceAssembler.copy(reception, entity);
        var saved = persistence.saveAndFlush(entity);
        reception.assignId(new RawMaterialReceptionId(saved.getId()));
        if (isNew) reception.onCreated();
        events.publishAndClearEvents(reception);
        return reception;
    }

    @Override
    public List<RawMaterialReception> findAll() {
        return persistence.findAll(Sort.by("id")).stream()
                .map(RawMaterialReceptionPersistenceAssembler::toDomain).toList();
    }

    @Override
    public Optional<RawMaterialReception> findById(RawMaterialReceptionId id) {
        return persistence.findById(id.value()).map(RawMaterialReceptionPersistenceAssembler::toDomain);
    }
}
