package com.molinex.platform.iam.infrastructure.persistence.jpa.adapters;

import com.molinex.platform.shared.infrastructure.events.DomainEventPublisher;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.repositories.UserRepository;
import com.molinex.platform.iam.infrastructure.persistence.jpa.repositories.UserPersistenceRepository;
import com.molinex.platform.iam.infrastructure.persistence.jpa.assemblers.UserPersistenceAssembler;

@Repository
@RequiredArgsConstructor
@Transactional
public class UserRepositoryImpl implements UserRepository {
    private final UserPersistenceRepository persistence;
    private final DomainEventPublisher events;

    public User save(User aggregate) {
        boolean isNew = aggregate.getId() == null;
        var entity = isNew ? new com.molinex.platform.iam.infrastructure.persistence.jpa.entities.UserPersistenceEntity()
                : persistence.findById(aggregate.getId().value()).orElseThrow();
        UserPersistenceAssembler.copy(aggregate, entity);
        persistence.saveAndFlush(entity);
        aggregate.assignId(new UserId(entity.getId()));
        if (isNew) aggregate.onRegistered();
        events.publishAndClearEvents(aggregate);
        return aggregate;
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(UserId id) {
        return persistence.findById(id.value()).map(UserPersistenceAssembler::toDomainFromPersistence);
    }

    @Transactional(readOnly = true)
    public List<User> findAllByMillId(MillId millId) {
        return persistence.findAllByMillId(millId.value()).stream().map(UserPersistenceAssembler::toDomainFromPersistence).toList();
    }

    @Transactional(readOnly = true)
    public Optional<User> findByIdAndMillId(UserId id, MillId millId) {
        return persistence.findByIdAndMillId(id.value(), millId.value()).map(UserPersistenceAssembler::toDomainFromPersistence);
    }

    public boolean existsByEmail(EmailAddress email) {
        return persistence.existsByEmail(email);
    }

    public Optional<User> findByEmail(EmailAddress email) {
        return persistence.findByEmail(email).map(UserPersistenceAssembler::toDomainFromPersistence);
    }
}
