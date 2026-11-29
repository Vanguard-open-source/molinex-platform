package com.molinex.platform.intelligence.infrastructure.persistence.jpa.assemblers;
import com.molinex.platform.intelligence.infrastructure.persistence.jpa.entities.AlertPersistenceEntity;
import com.molinex.platform.intelligence.domain.model.aggregates.Alert;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
public final class AlertPersistenceAssembler {
    private AlertPersistenceAssembler() {}
    public static Alert toDomain(AlertPersistenceEntity e) {
        return new Alert(new AlertId(e.getId()), new OperationalAnomalyId(e.getAnomaly().getId()), e.getPriority(), e.getGeneratedAt(), e.getStatus());
    }
    public static void copy(Alert d, AlertPersistenceEntity e) {
        e.setPriority(d.getPriority()); e.setStatus(d.getStatus()); e.setGeneratedAt(d.getGeneratedAt());
    }
}
