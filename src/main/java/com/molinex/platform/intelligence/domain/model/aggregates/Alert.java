package com.molinex.platform.intelligence.domain.model.aggregates;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.model.events.OperationalAlertGenerated;
import com.molinex.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import java.time.Instant;
import lombok.Getter;
@Getter
public class Alert extends AbstractDomainAggregateRoot<Alert> {
    private AlertId id;
    private final OperationalAnomalyId anomalyId;
    private final AlertPriority priority;
    private final Instant generatedAt;
    private AlertStatus status;
    public Alert(AlertId id, OperationalAnomalyId anomalyId, AlertPriority priority, Instant generatedAt, AlertStatus status) {
        this.id = id; if (anomalyId == null) throw new IllegalArgumentException("validation.alert.anomaly-id.required"); this.anomalyId = anomalyId;
        if (priority == null) throw new IllegalArgumentException("validation.alert.priority.required"); this.priority = priority; if (generatedAt == null) throw new IllegalArgumentException("validation.alert.generated-at.required"); this.generatedAt = generatedAt;
        if (status == null) throw new IllegalArgumentException("validation.alert.status.required"); this.status = status;
    }
    public void assignId(AlertId id) {
        if (this.id != null && !this.id.equals(id)) throw new IllegalArgumentException("validation.identity.immutable");
        if (id == null) throw new IllegalArgumentException("validation.identity.required"); this.id = id;
    }
    public void attend(AlertAction action) {
        if (action == null) throw new IllegalArgumentException("validation.alert.action.required");
        if (action == AlertAction.ACKNOWLEDGE) {
            if (status == AlertStatus.CLOSED) throw new IllegalStateException("validation.alert.acknowledge.closed");
            if (status == AlertStatus.ACKNOWLEDGED) return;
            status = AlertStatus.ACKNOWLEDGED; registerDomainEvent(new com.molinex.platform.intelligence.domain.model.events.OperationalAlertStatusChanged(id.value()));
        } else {
            if (status == AlertStatus.OPEN) throw new IllegalStateException("validation.alert.close.unacknowledged");
            if (status == AlertStatus.CLOSED) return;
            status = AlertStatus.CLOSED; registerDomainEvent(new com.molinex.platform.intelligence.domain.model.events.OperationalAlertStatusChanged(id.value()));
        }
    }
    public void onCreated() { registerDomainEvent(new OperationalAlertGenerated(id.value())); }
}

