package com.molinex.platform.commercial.domain.model.valueobjects;
public enum SubscriptionStatus {
    PENDING_PAYMENT, ACTIVE, PAST_DUE, CANCELED, EXPIRED;
    public boolean reservesCurrentSlot() { return this != CANCELED && this != EXPIRED; }
}

