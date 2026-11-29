package com.molinex.platform.shared.infrastructure.persistence.jpa.entities;

import com.molinex.platform.shared.infrastructure.tenancy.MillContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import org.hibernate.annotations.TenantId;

@Getter
@MappedSuperclass
public abstract class MillScopedPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @TenantId
    @Column(name = "mill_id", nullable = false, updatable = false)
    private Long millId;

    @PrePersist
    protected void requireMillScope() {
        if (MillContext.current().isEmpty())
            throw new IllegalStateException("validation.mill.context.required");
    }
}

