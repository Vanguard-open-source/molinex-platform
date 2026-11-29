package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import java.time.Instant;

/** Called under the owning subscription's write lock. Remote expiry precedes local cancellation. */
@Service @RequiredArgsConstructor
public class PendingCheckoutCancellationService {
    private final PaymentCheckoutStore checkouts;
    private final SubscriptionPaymentGateway gateway;
    public boolean expireBeforeCancellation(Subscription subscription) {
        var existing=checkouts.find(subscription.getMillId().value(),subscription.getId().value());
        if(existing.isEmpty())return true;
        var intent=existing.get();
        if(intent.sessionId()==null) {
            if(intent.createdAt().plusSeconds(20*3600).isBefore(Instant.now()))throw new PaymentGatewayException();
            intent=checkouts.save(intent.linked(gateway.create(intent,subscription.getContract())));
        }
        var session=gateway.retrieve(intent,intent.sessionId());
        if("open".equals(session.status()))session=gateway.expire(intent);
        if(!"expired".equals(session.status()))return false;
        checkouts.save(intent.linked(session));return true;
    }
}
