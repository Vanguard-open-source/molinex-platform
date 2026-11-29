package com.molinex.platform.reporting.application.internal.eventhandlers;
import com.molinex.platform.reporting.application.projectionservices.ReportingProjectionService;
import com.molinex.platform.shared.interfaces.events.PublishedMetricEvent;
import com.molinex.platform.shared.application.tenancy.MillScope;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
/** Updates a read model after commit; this is not a business policy or command. */
@Component @RequiredArgsConstructor
public class ReportingDomainEventSubscriber {
    private final ReportingProjectionService projections;
    private final MillScope scopes;
    @TransactionalEventListener
    public void on(PublishedMetricEvent event) { scopes.run(event.millId(), () -> projections.handle(event)); }
}
