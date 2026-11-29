package com.molinex.platform.iam.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.repositories.MillRepository;
import com.molinex.platform.iam.infrastructure.persistence.jpa.repositories.MillPersistenceRepository;
import com.molinex.platform.iam.infrastructure.persistence.jpa.assemblers.MillPersistenceAssembler;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;
@Repository @RequiredArgsConstructor @Transactional
public class MillRepositoryImpl implements MillRepository {
    private final MillPersistenceRepository persistence;
    private final DomainEventPublisher events;
    public Mill save(Mill mill) {
        if (mill.getId() != null) throw new IllegalArgumentException("validation.mill.registration.once");
        var saved = persistence.saveAndFlush(MillPersistenceAssembler.toPersistence(mill));
        mill.assignId(new MillId(saved.getId()));
        mill.onCreated();
        events.publishAndClearEvents(mill);
        return mill;
    }
    @Transactional(readOnly = true)
    public Optional<Mill> findById(MillId id) { return persistence.findById(id.value()).map(MillPersistenceAssembler::toDomain); }
    @Transactional(readOnly = true)
    public List<Mill> findActive() {
        return persistence.findByStatusOrderByIdAsc(MillStatus.ACTIVE).stream().map(MillPersistenceAssembler::toDomain).toList();
    }
}

