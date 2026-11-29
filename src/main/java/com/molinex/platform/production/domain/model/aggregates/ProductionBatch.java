package com.molinex.platform.production.domain.model.aggregates;

import com.molinex.platform.production.domain.model.events.ProductionBatchRegistered;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import com.molinex.platform.production.domain.model.valueobjects.BatchCode;
import com.molinex.platform.production.domain.model.valueobjects.BatchRegistrationDateTime;
import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.domain.model.valueobjects.RawMaterialReceptionId;

import java.time.Instant;

public final class ProductionBatch extends AbstractDomainAggregateRoot<ProductionBatch> {

    private ProductionBatchId id;
    private final BatchCode code;
    private final RawMaterialReceptionId receptionId;
    private final BatchRegistrationDateTime registeredAt;

    private ProductionBatch(BatchCode code, RawMaterialReceptionId receptionId,
                            BatchRegistrationDateTime registeredAt) {
        if (code == null) throw new IllegalArgumentException("validation.production-batch.code.required"); this.code = code;
        if (receptionId == null) throw new IllegalArgumentException("validation.production-batch.reception-id.required"); this.receptionId = receptionId;
        if (registeredAt == null) throw new IllegalArgumentException("validation.production-batch.registered-at.required"); this.registeredAt = registeredAt;
    }

    public static ProductionBatch register(BatchCode code, RawMaterialReceptionId receptionId,
                                           BatchRegistrationDateTime registeredAt) {
        return new ProductionBatch(code, receptionId, registeredAt);
    }

    public void assignId(ProductionBatchId id) {
        if (this.id != null) {
            throw new IllegalStateException("validation.production-batch.identity.assigned");
        }
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }

    public void onCreated() {
        if (id == null) {
            throw new IllegalStateException("validation.production-batch.event.identity.required");
        }
        registerDomainEvent(new ProductionBatchRegistered(id, receptionId, Instant.now()));
    }

    public ProductionBatchId id() {
        return id;
    }

    public BatchCode code() {
        return code;
    }

    public RawMaterialReceptionId receptionId() {
        return receptionId;
    }

    public BatchRegistrationDateTime registeredAt() {
        return registeredAt;
    }
}
