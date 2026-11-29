package com.molinex.platform.production.infrastructure.persistence.jpa.adapters;

import com.molinex.platform.production.domain.model.aggregates.ProductionBatch;
import com.molinex.platform.production.domain.model.valueobjects.BatchCode;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;

import com.molinex.platform.production.domain.repositories.ProductionBatchRepository;
import com.molinex.platform.production.infrastructure.persistence.jpa.assemblers.ProductionBatchPersistenceAssembler;
import com.molinex.platform.production.infrastructure.persistence.jpa.repositories.ProductionBatchPersistenceRepository;
import com.molinex.platform.production.infrastructure.persistence.jpa.repositories.RawMaterialReceptionPersistenceRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;

import java.util.List;
import java.util.Optional;

@Repository
public class ProductionBatchRepositoryImpl implements ProductionBatchRepository {

    private final DomainEventPublisher events;
    private final ProductionBatchPersistenceRepository batches;
    private final RawMaterialReceptionPersistenceRepository receptions;

    public ProductionBatchRepositoryImpl(ProductionBatchPersistenceRepository batches,
                                         RawMaterialReceptionPersistenceRepository receptions, DomainEventPublisher events) {
        this.events = events;
        this.batches = batches;
        this.receptions = receptions;
    }

    @Override
    public boolean existsByCode(BatchCode code) {
        return batches.existsByCode(code.value());
    }

    @Override
    @Transactional
    public ProductionBatch save(ProductionBatch batch) {
        if (batch.id() != null) {
            throw new IllegalArgumentException("validation.production-batch.registration.once");
        }
        var reception = receptions.getReferenceById(batch.receptionId().value());
        var entity = ProductionBatchPersistenceAssembler.toEntity(batch, reception);
        var saved = batches.saveAndFlush(entity);
        batch.assignId(new ProductionBatchId(saved.getId()));
        batch.onCreated();
        events.publishAndClearEvents(batch);
        return batch;
    }

    @Override
    public List<ProductionBatch> findAvailable() {
        return batches.findAll(Sort.by("id")).stream().map(ProductionBatchPersistenceAssembler::toDomain).toList();
    }

    @Override
    public Optional<ProductionBatch> findById(ProductionBatchId id) {
        return batches.findById(id.value()).map(ProductionBatchPersistenceAssembler::toDomain);
    }
}
