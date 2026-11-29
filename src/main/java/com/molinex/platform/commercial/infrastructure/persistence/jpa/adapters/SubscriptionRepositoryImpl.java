package com.molinex.platform.commercial.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.SubscriptionPersistenceEntity;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories.SubscriptionPersistenceRepository;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.assemblers.SubscriptionPersistenceAssembler;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;

@Repository @RequiredArgsConstructor @Transactional
public class SubscriptionRepositoryImpl implements SubscriptionRepository {
    private final SubscriptionPersistenceRepository persistence;
    private final CurrentMillProvider currentMill;
    private final DomainEventPublisher events;

    public Subscription save(Subscription subscription) {
        if (subscription.getMillId().value() != currentMill.requireMillId())
            throw new IllegalArgumentException("validation.subscription.mill.context");
        boolean isNew = subscription.getId() == null;
        var entity = isNew ? new SubscriptionPersistenceEntity() : persistence.findById(subscription.getId().value()).orElseThrow();
        SubscriptionPersistenceAssembler.copy(subscription, entity);
        persistence.saveAndFlush(entity);
        if (isNew) {
            subscription.assignId(new SubscriptionId(entity.getId()));
            subscription.onCreated();
        }
        events.publishAndClearEvents(subscription);
        return subscription;
    }
    @Transactional(readOnly = true)
    public Optional<Subscription> findCurrent() { return persistence.findByCurrentSlot(1).map(SubscriptionPersistenceAssembler::toDomain); }
    @Transactional(readOnly = true)
    public Optional<Subscription> findById(SubscriptionId id) { return persistence.findById(id.value()).map(SubscriptionPersistenceAssembler::toDomain); }
    public Optional<Subscription> findByIdForUpdate(SubscriptionId id) { return persistence.findForUpdate(id.value()).map(SubscriptionPersistenceAssembler::toDomain); }
    @Transactional(readOnly = true)
    public List<Subscription> findAll() {
        return persistence.findAllByOrderByRequestedAtDescIdDesc().stream().map(SubscriptionPersistenceAssembler::toDomain).toList();
    }
}

