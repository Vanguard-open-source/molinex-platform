package com.molinex.platform.production.domain.model.aggregates;

import com.molinex.platform.production.domain.model.valueobjects.MaterialOrigin;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;
import com.molinex.platform.production.domain.model.valueobjects.Supplier;
import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.production.domain.model.events.RawMaterialReceptionRecorded;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;

public class RawMaterialReception extends AbstractDomainAggregateRoot<RawMaterialReception> {

    private RawMaterialReceptionId id;
    private final Instant receivedAt;
    private final Supplier supplier;
    private final MaterialOrigin origin;
    private final Weight quantity;

    public RawMaterialReception(RawMaterialReceptionId id, Instant receivedAt, Supplier supplier,
                                MaterialOrigin origin, Weight quantity) {
        if (receivedAt == null || supplier == null || origin == null || quantity == null) {
            throw new IllegalArgumentException("validation.raw-material-reception.required-fields");
        }
        if (quantity.value().signum() <= 0) {
            throw new IllegalArgumentException("validation.raw-material-reception.weight.positive");
        }
        this.id = id;
        this.receivedAt = receivedAt;
        this.supplier = supplier;
        this.origin = origin;
        this.quantity = quantity;
    }

    public void assignId(RawMaterialReceptionId id) {
        if (this.id != null && !this.id.equals(id)) {
            throw new IllegalArgumentException("validation.identity.immutable");
        }
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }

    public void onCreated() {
        if (id == null) throw new IllegalStateException("validation.identity.required");
        registerDomainEvent(new RawMaterialReceptionRecorded(id.value()));
    }

    public RawMaterialReceptionId getId() {
        return id;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public MaterialOrigin getOrigin() {
        return origin;
    }

    public Weight getQuantity() {
        return quantity;
    }
}
