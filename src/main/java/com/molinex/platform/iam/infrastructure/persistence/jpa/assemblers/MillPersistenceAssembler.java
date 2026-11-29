package com.molinex.platform.iam.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.infrastructure.persistence.jpa.entities.MillPersistenceEntity;
public final class MillPersistenceAssembler {
    private MillPersistenceAssembler() {}
    public static Mill toDomain(MillPersistenceEntity e) {
        return new Mill(new MillId(e.getId()), new MillName(e.getName()), new CompanyName(e.getCompanyName()),
                new UserId(e.getOwnerId()), e.getStatus());
    }
    public static MillPersistenceEntity toPersistence(Mill mill) {
        var entity = new MillPersistenceEntity();
        entity.setId(mill.getId() == null ? null : mill.getId().value());
        entity.setName(mill.getName().value());
        entity.setCompanyName(mill.getCompanyName().value());
        entity.setOwnerId(mill.getOwnerId().value());
        entity.setStatus(mill.getStatus());
        return entity;
    }
}

