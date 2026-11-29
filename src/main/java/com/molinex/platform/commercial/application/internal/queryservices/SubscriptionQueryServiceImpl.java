package com.molinex.platform.commercial.application.internal.queryservices;
import com.molinex.platform.commercial.application.queryservices.SubscriptionQueryService;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.queries.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.Optional;

@Service @RequiredArgsConstructor @Transactional(readOnly = true)
@PreAuthorize("hasRole('ADMINISTRATOR')")
public class SubscriptionQueryServiceImpl implements SubscriptionQueryService {
    private final SubscriptionRepository subscriptions;
    public List<Subscription> handle(GetSubscriptionsQuery query) { return subscriptions.findAll(); }
    public Optional<Subscription> handle(GetCurrentSubscriptionQuery query) { return subscriptions.findCurrent(); }
    public Optional<Subscription> handle(GetSubscriptionByIdQuery query) { return subscriptions.findById(query.id()); }
}

