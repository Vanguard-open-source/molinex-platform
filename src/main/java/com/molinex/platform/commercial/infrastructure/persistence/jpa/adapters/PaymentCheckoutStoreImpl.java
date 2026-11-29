package com.molinex.platform.commercial.infrastructure.persistence.jpa.adapters;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.entities.*;
import com.molinex.platform.commercial.infrastructure.persistence.jpa.repositories.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.time.Instant;
import java.util.*;

@Repository @RequiredArgsConstructor @Transactional
public class PaymentCheckoutStoreImpl implements PaymentCheckoutStore {
    private final PaymentCheckoutPersistenceRepository checkouts;
    private final PaymentEventReceiptPersistenceRepository receipts;
    @Transactional(readOnly=true) public Optional<PaymentCheckout> find(long millId,long subscriptionId) {
        return checkouts.findByMillIdAndSubscriptionId(millId,subscriptionId).map(this::toValue);
    }
    @Transactional(readOnly=true) public Optional<PaymentCheckout> find(UUID key) {
        return checkouts.findById(key.toString()).map(this::toValue);
    }
    public PaymentCheckout save(PaymentCheckout value) {
        var row=checkouts.findById(value.key().toString()).orElseGet(PaymentCheckoutPersistenceEntity::new);
        if(row.getCorrelationKey()!=null && (row.getMillId()!=value.millId() || row.getSubscriptionId()!=value.subscriptionId()
                || !row.getCreatedAt().equals(value.createdAt()) || row.getSessionId()!=null && !row.getSessionId().equals(value.sessionId())))
            throw new PaymentGatewayException();
        row.setCorrelationKey(value.key().toString()); row.setMillId(value.millId()); row.setSubscriptionId(value.subscriptionId());
        row.setCreatedAt(value.createdAt()); row.setSessionId(value.sessionId()); row.setUrl(value.url()); row.setExpiresAt(value.expiresAt());
        checkouts.saveAndFlush(row); return toValue(row);
    }
    @Transactional(readOnly=true) public boolean processed(String eventId) { return receipts.existsById(eventId); }
    public void markProcessed(String eventId,UUID key) {
        var row=new PaymentEventReceiptPersistenceEntity();row.setEventId(eventId);row.setCorrelationKey(key.toString());row.setProcessedAt(Instant.now());
        receipts.saveAndFlush(row);
    }
    private PaymentCheckout toValue(PaymentCheckoutPersistenceEntity row) {
        return new PaymentCheckout(UUID.fromString(row.getCorrelationKey()),row.getMillId(),row.getSubscriptionId(),row.getCreatedAt(),
                row.getSessionId(),row.getUrl(),row.getExpiresAt());
    }
}
