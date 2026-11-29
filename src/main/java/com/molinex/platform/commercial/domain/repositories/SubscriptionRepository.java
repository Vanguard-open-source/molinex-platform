package com.molinex.platform.commercial.domain.repositories;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import java.util.List;
import java.util.Optional;
public interface SubscriptionRepository {
    Subscription save(Subscription subscription);
    Optional<Subscription> findCurrent();
    Optional<Subscription> findById(SubscriptionId id);
    Optional<Subscription> findByIdForUpdate(SubscriptionId id);
    List<Subscription> findAll();
}

