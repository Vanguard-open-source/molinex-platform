package com.molinex.platform.commercial.domain.model.aggregates;

import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.model.events.*;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;
import java.time.Instant;
import java.util.Objects;
import com.molinex.platform.commercial.domain.model.events.SubscriptionCancellationChanged;

@Getter
public class Subscription extends AbstractDomainAggregateRoot<Subscription> {
    private SubscriptionId id;
    private final SubscribedMillId millId;
    private final PlanContract contract;
    private final Instant requestedAt;
    private SubscriptionStatus status;
    private ExternalSubscriptionReference externalReference;
    private SubscriptionPeriod currentPeriod;
    private Instant activatedAt;
    private Instant endedAt;
    private Instant cancellationEffectiveAt;

    public Subscription(SubscriptionId id, SubscribedMillId millId, PlanContract contract, Instant requestedAt,
                        SubscriptionStatus status, ExternalSubscriptionReference externalReference,
                        SubscriptionPeriod currentPeriod, Instant activatedAt, Instant endedAt) {
        this(id,millId,contract,requestedAt,status,externalReference,currentPeriod,activatedAt,endedAt,null);
    }

    public Subscription(SubscriptionId id, SubscribedMillId millId, PlanContract contract, Instant requestedAt,
                        SubscriptionStatus status, ExternalSubscriptionReference externalReference,
                        SubscriptionPeriod currentPeriod, Instant activatedAt, Instant endedAt, Instant cancellationEffectiveAt) {
        if (millId == null) throw new IllegalArgumentException("validation.subscription.mill.required");
        if (contract == null) throw new IllegalArgumentException("validation.subscription.contract.required");
        if (requestedAt == null || status == null) throw new IllegalArgumentException("validation.subscription.state.valid");
        boolean paidHistory = externalReference != null && currentPeriod != null && activatedAt != null;
        if ((externalReference != null || currentPeriod != null || activatedAt != null) && !paidHistory)
            throw new IllegalArgumentException("validation.subscription.state.valid");
        if (id == null && status != SubscriptionStatus.PENDING_PAYMENT
                || (status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.PAST_DUE) && !paidHistory
                || status == SubscriptionStatus.PENDING_PAYMENT && paidHistory
                || status.reservesCurrentSlot() == (endedAt != null)
                || activatedAt != null && activatedAt.isBefore(requestedAt)
                || endedAt != null && (endedAt.isBefore(requestedAt) || activatedAt != null && endedAt.isBefore(activatedAt)))
            throw new IllegalArgumentException("validation.subscription.state.valid");
        this.id = id;
        this.millId = millId;
        this.contract = contract;
        this.requestedAt = requestedAt;
        this.status = status;
        this.externalReference = externalReference;
        this.currentPeriod = currentPeriod;
        this.activatedAt = activatedAt;
        this.endedAt = endedAt;
        if(cancellationEffectiveAt!=null && (!paidHistory || !status.reservesCurrentSlot() || cancellationEffectiveAt.isBefore(requestedAt)))
            throw new IllegalArgumentException("validation.subscription.cancellation.state");
        this.cancellationEffectiveAt=cancellationEffectiveAt;
    }

    public static Subscription request(SubscribedMillId millId, PlanContract contract, Instant requestedAt) {
        return new Subscription(null, millId, contract, requestedAt, SubscriptionStatus.PENDING_PAYMENT, null, null, null, null);
    }

    public void assignId(SubscriptionId id) {
        if (id == null) throw new IllegalArgumentException("validation.identity.required");
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        this.id = id;
    }

    public void onCreated() {
        requireIdentity();
        registerDomainEvent(new SubscriptionRequested(id.value(), millId.value(), contract.planCode(), requestedAt));
    }

    /** Application use after a trusted payment adapter has confirmed the provider's facts. */
    public void activate(ExternalSubscriptionReference reference, SubscriptionPeriod period, Instant confirmedAt) {
        requireIdentity();
        requireTime(confirmedAt);
        if (reference == null || period == null || !period.contains(confirmedAt))
            throw new IllegalArgumentException("validation.subscription.payment.valid");
        if (!status.reservesCurrentSlot()) throw new IllegalStateException("validation.subscription.transition.invalid");
        if (externalReference != null && !externalReference.equals(reference))
            throw new IllegalArgumentException("validation.subscription.external-reference.immutable");
        if (status == SubscriptionStatus.ACTIVE && period.equals(currentPeriod)) return;
        if (currentPeriod != null && period.end().isBefore(currentPeriod.end()))
            throw new IllegalArgumentException("validation.subscription.period.older");
        externalReference = reference;
        currentPeriod = period;
        if (activatedAt == null) activatedAt = confirmedAt;
        status = SubscriptionStatus.ACTIVE;
        changed(confirmedAt);
    }

    public void markPastDue(Instant occurredAt) {
        requireIdentity();
        requireTime(occurredAt);
        if (status == SubscriptionStatus.PAST_DUE) return;
        if (status != SubscriptionStatus.ACTIVE) throw new IllegalStateException("validation.subscription.transition.invalid");
        status = SubscriptionStatus.PAST_DUE;
        changed(occurredAt);
    }

    public void cancelPending(Instant occurredAt) {
        requireIdentity();
        requireTime(occurredAt);
        if (status != SubscriptionStatus.PENDING_PAYMENT)
            throw new IllegalStateException("validation.subscription.cancel.pending-only");
        finish(SubscriptionStatus.CANCELED, occurredAt);
    }

    public void endConfirmed(SubscriptionStatus terminalStatus, Instant occurredAt) {
        requireIdentity();
        requireTime(occurredAt);
        if (terminalStatus != SubscriptionStatus.CANCELED && terminalStatus != SubscriptionStatus.EXPIRED)
            throw new IllegalArgumentException("validation.subscription.transition.invalid");
        if (!status.reservesCurrentSlot()) {
            if (status == terminalStatus) return;
            throw new IllegalStateException("validation.subscription.transition.invalid");
        }
        finish(terminalStatus, occurredAt);
    }

    public boolean grantsAccessAt(Instant at) {
        return status == SubscriptionStatus.ACTIVE && currentPeriod != null && currentPeriod.contains(at);
    }

    public boolean grantsFeatureAt(PlanFeature feature, Instant at) {
        return feature!=null && grantsAccessAt(at) && contract.features().contains(feature);
    }

    public boolean isCancellationScheduled() { return cancellationEffectiveAt!=null; }

    /** Only an application service with a confirmed provider snapshot calls this transition. */
    public void confirmCancellationSchedule(Instant effectiveAt, Instant confirmedAt) {
        requireIdentity();requireTime(confirmedAt);
        if(externalReference==null || currentPeriod==null || !status.reservesCurrentSlot()
                || effectiveAt!=null && effectiveAt.isBefore(requestedAt))
            throw new IllegalStateException("validation.subscription.cancellation.state");
        if(Objects.equals(cancellationEffectiveAt,effectiveAt))return;
        cancellationEffectiveAt=effectiveAt;
        registerDomainEvent(new SubscriptionCancellationChanged(
                id.value(),millId.value(),effectiveAt,confirmedAt));
    }

    private void finish(SubscriptionStatus target, Instant time) {
        status = target;
        endedAt = time;
        cancellationEffectiveAt = null;
        changed(time);
    }
    private void changed(Instant time) {
        registerDomainEvent(new SubscriptionStatusChanged(id.value(), millId.value(), status, time));
    }
    private void requireIdentity() {
        if (id == null) throw new IllegalStateException("validation.identity.required");
    }
    private void requireTime(Instant time) {
        if (time == null || time.isBefore(requestedAt) || activatedAt != null && time.isBefore(activatedAt))
            throw new IllegalArgumentException("validation.subscription.time.valid");
    }
}

