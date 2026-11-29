package com.molinex.platform.production.domain.model.aggregates;

import com.molinex.platform.production.domain.model.valueobjects.ProductionBatchId;
import com.molinex.platform.production.domain.model.valueobjects.ProductionDetails;
import com.molinex.platform.production.domain.model.valueobjects.ProductionRecordId;
import com.molinex.platform.production.domain.model.events.ProductionInformationRecorded;
import com.molinex.platform.production.domain.model.events.ProductionInformationUpdated;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;

import java.time.Instant;

public class ProductionRecord extends AbstractDomainAggregateRoot<ProductionRecord> {

    private ProductionRecordId id;
    private final ProductionBatchId batchId;
    private final Instant recordedAt;
    private ProductionDetails details;

    public ProductionRecord(ProductionRecordId id, ProductionBatchId batchId, ProductionDetails details,
                            Instant recordedAt) {
        if (batchId == null || details == null || recordedAt == null) {
            throw new IllegalArgumentException("validation.production-record.required-fields");
        }
        this.id = id;
        this.batchId = batchId;
        this.details = details;
        this.recordedAt = recordedAt;
    }

    public void assignId(ProductionRecordId id) {
        if (id == null) throw new IllegalArgumentException("validation.identity.required");
        if (this.id != null && !this.id.equals(id))
            throw new IllegalArgumentException("validation.identity.immutable");
        this.id = id;
    }

    public void onCreated() {
        if (id == null) throw new IllegalStateException("validation.identity.required");
        registerDomainEvent(new ProductionInformationRecorded(id.value()));
    }

    public void updateDetails(ProductionBatchId batchId, ProductionDetails details) {
        if (!this.batchId.equals(batchId)) {
            throw new IllegalArgumentException("validation.production-record.batch.immutable");
        }
        if (details == null) {
            throw new IllegalArgumentException("validation.production-record.details.required");
        }
        this.details = details;
        if (id != null) registerDomainEvent(new ProductionInformationUpdated(id.value()));
    }

    public ProductionRecordId id() {
        return id;
    }

    public ProductionBatchId batchId() {
        return batchId;
    }

    public Instant recordedAt() {
        return recordedAt;
    }

    public ProductionDetails details() {
        return details;
    }
}
