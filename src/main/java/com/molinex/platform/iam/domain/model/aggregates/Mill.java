package com.molinex.platform.iam.domain.model.aggregates;

import com.molinex.platform.iam.domain.model.valueobjects.*;
import com.molinex.platform.iam.domain.model.events.MillRegistered;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

@Getter
public class Mill extends AbstractDomainAggregateRoot<Mill> {
    private MillId id;
    private final MillName name;
    private final CompanyName companyName;
    private final UserId ownerId;
    private final MillStatus status;

    public Mill(MillId id, MillName name, CompanyName companyName, UserId ownerId, MillStatus status) {
        if (name == null) throw new IllegalArgumentException("validation.mill.name.valid");
        if (companyName == null) throw new IllegalArgumentException("validation.mill.company-name.valid");
        if (ownerId == null) throw new IllegalArgumentException("validation.user.id.positive");
        if (status == null) throw new IllegalArgumentException("validation.status.required");
        this.id = id;
        this.name = name;
        this.companyName = companyName;
        this.ownerId = ownerId;
        this.status = status;
    }

    public void assignId(MillId id) {
        if (id == null) throw new IllegalArgumentException("validation.identity.required");
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        this.id = id;
    }

    public void onCreated() {
        if (id == null) throw new IllegalStateException("validation.identity.required");
        registerDomainEvent(new MillRegistered(id.value(), ownerId.value()));
    }
}

