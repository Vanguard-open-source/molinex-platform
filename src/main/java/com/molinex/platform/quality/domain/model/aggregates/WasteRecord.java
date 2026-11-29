package com.molinex.platform.quality.domain.model.aggregates;

import com.molinex.platform.productionqualitysharedkernel.domain.model.valueobjects.Weight;
import com.molinex.platform.quality.domain.model.events.ProductionWasteRecorded;
import com.molinex.platform.quality.domain.model.valueobjects.Percentage;
import com.molinex.platform.quality.domain.model.valueobjects.ProductionRecordId;
import com.molinex.platform.quality.domain.model.valueobjects.WasteRecordId;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Getter
public class WasteRecord extends AbstractDomainAggregateRoot<WasteRecord> {
    private WasteRecordId id;
    private ProductionRecordId productionRecordId;
    private Weight quantity;
    private Weight baseWeight;
    private Percentage percentage;
    private Instant recordedAt;

    public WasteRecord(WasteRecordId id, ProductionRecordId productionRecordId, Weight quantity, Weight baseWeight,
            Percentage percentage, Instant recordedAt) {
        this.id = id;
        if (productionRecordId == null) throw new IllegalArgumentException("validation.production-record-id.required");
        if (quantity == null) throw new IllegalArgumentException("validation.waste-record.quantity.required");
        if (recordedAt == null) throw new IllegalArgumentException("validation.recorded-at.required");
        if (!quantity.isNonNegative()) throw new IllegalArgumentException("validation.waste-record.quantity.non-negative");
        if (baseWeight != null &&
                (!baseWeight.isPositive() || quantity.inKilograms().compareTo(baseWeight.inKilograms()) > 0))
            throw new IllegalArgumentException("validation.waste-record.base-weight.invalid");
        percentage = baseWeight == null ? null : new Percentage(quantity.inKilograms().multiply(new BigDecimal("100"))
                .divide(baseWeight.inKilograms(), 2, RoundingMode.HALF_UP));
        this.productionRecordId = productionRecordId;
        this.quantity = quantity;
        this.baseWeight = baseWeight;
        this.percentage = percentage;
        this.recordedAt = recordedAt;
    }

    public void assignId(WasteRecordId id) {
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }

    public void onCreated() {
        registerDomainEvent(new ProductionWasteRecorded(id.value()));
    }

}
