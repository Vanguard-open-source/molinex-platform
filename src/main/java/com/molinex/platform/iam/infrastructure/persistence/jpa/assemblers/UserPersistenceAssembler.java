package com.molinex.platform.iam.infrastructure.persistence.jpa.assemblers;

import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.model.valueobjects.MillId;
import com.molinex.platform.iam.domain.model.valueobjects.MillMembership;
import com.molinex.platform.iam.infrastructure.persistence.jpa.embeddables.MillMembershipPersistenceEmbeddable;
import java.util.LinkedHashSet;
import java.util.stream.Collectors;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.infrastructure.persistence.jpa.entities.UserPersistenceEntity;

public final class UserPersistenceAssembler {
    private UserPersistenceAssembler() {
    }

    public static User toDomainFromPersistence(UserPersistenceEntity entity) {
        return new User(entity.getId() == null ? null : new UserId(entity.getId()), entity.getEmail(),
                entity.getCredential(), entity.getProfile(), entity.getMemberships().stream()
                        .map(m -> new MillMembership(new MillId(m.getMillId()), m.getRole())).toList(), entity.getStatus());
    }

    public static UserPersistenceEntity toPersistenceFromDomain(User aggregate) {
        var entity = new UserPersistenceEntity();
        entity.setId(aggregate.getId() == null ? null : aggregate.getId().value());
        copy(aggregate, entity);
        return entity;
    }

    public static void copy(User aggregate, UserPersistenceEntity entity) {
        entity.setEmail(aggregate.getEmail());
        entity.setCredential(aggregate.getCredential());
        entity.setProfile(aggregate.getProfile());
        entity.getMemberships().clear();
        entity.getMemberships().addAll(aggregate.getMemberships().stream()
                .map(m -> new MillMembershipPersistenceEmbeddable(m.millId().value(), m.role()))
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        entity.setStatus(aggregate.getStatus());
    }
}
