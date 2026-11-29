package com.molinex.platform.commercial.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.SubscriptionPersistenceEntity;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.embeddables.PlanContractPersistenceEmbeddable;

public final class SubscriptionPersistenceAssembler {
    private SubscriptionPersistenceAssembler() {}
    public static void copy(Subscription subscription, SubscriptionPersistenceEntity entity) {
        var source = subscription.getContract();
        var contract = new PlanContractPersistenceEmbeddable();
        contract.setPlanCode(source.planCode());
        contract.setAmount(source.price().amount());
        contract.setCurrency(source.price().currency());
        contract.setBillingPeriod(source.price().billingPeriod());
        contract.setFeatures(source.features());
        entity.setContract(contract);
        entity.setRequestedAt(subscription.getRequestedAt());
        entity.setStatus(subscription.getStatus());
        entity.setCurrentSlot(subscription.getStatus().reservesCurrentSlot() ? 1 : null);
        entity.setExternalReference(subscription.getExternalReference() == null ? null : subscription.getExternalReference().value());
        entity.setPeriodStart(subscription.getCurrentPeriod() == null ? null : subscription.getCurrentPeriod().start());
        entity.setPeriodEnd(subscription.getCurrentPeriod() == null ? null : subscription.getCurrentPeriod().end());
        entity.setActivatedAt(subscription.getActivatedAt());
        entity.setEndedAt(subscription.getEndedAt());
        entity.setCancellationEffectiveAt(subscription.getCancellationEffectiveAt());
    }
    public static Subscription toDomain(SubscriptionPersistenceEntity entity) {
        var source = entity.getContract();
        var contract = new PlanContract(source.getPlanCode(), new PlanPrice(source.getAmount(), source.getCurrency(), source.getBillingPeriod()), source.getFeatures());
        return new Subscription(new SubscriptionId(entity.getId()), new SubscribedMillId(entity.getMillId()), contract,
                entity.getRequestedAt(), entity.getStatus(),
                entity.getExternalReference() == null ? null : new ExternalSubscriptionReference(entity.getExternalReference()),
                entity.getPeriodStart() == null ? null : new SubscriptionPeriod(entity.getPeriodStart(), entity.getPeriodEnd()),
                entity.getActivatedAt(), entity.getEndedAt(), entity.getCancellationEffectiveAt());
    }
}

