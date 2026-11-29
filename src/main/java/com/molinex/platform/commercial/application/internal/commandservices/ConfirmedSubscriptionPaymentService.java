package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.PaymentSnapshot;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import org.springframework.stereotype.Service;
import java.time.Instant;

/** Applies only facts confirmed by the payment port, shared by notifications and cancellation. */
@Service
public class ConfirmedSubscriptionPaymentService {
    public void apply(Subscription subscription,PaymentSnapshot payment,Instant at) {
        switch(payment.state()) {
            case PAID -> {
                if(payment.period().contains(at))subscription.activate(new ExternalSubscriptionReference(payment.subscriptionReference()),payment.period(),at);
            }
            case PAST_DUE -> { if(subscription.getStatus()==SubscriptionStatus.ACTIVE)subscription.markPastDue(at); }
            case CANCELED -> subscription.endConfirmed(SubscriptionStatus.CANCELED,at);
            case EXPIRED -> subscription.endConfirmed(SubscriptionStatus.EXPIRED,at);
            case PENDING -> { }
        }
        if(subscription.getExternalReference()!=null && subscription.getStatus().reservesCurrentSlot())
            subscription.confirmCancellationSchedule(payment.cancellationEffectiveAt(),at);
    }
}
