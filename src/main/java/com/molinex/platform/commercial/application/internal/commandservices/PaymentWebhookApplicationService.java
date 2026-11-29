package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import com.molinex.platform.shared.application.tenancy.MillScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
import java.time.Instant;

@Service @RequiredArgsConstructor
public class PaymentWebhookApplicationService implements com.molinex.platform.commercial.application.commandservices.PaymentNotificationCommandService {
    private final com.molinex.platform.commercial.application.commandservices.PlanPurchasePaymentNotificationCommandService visitorPurchases;
    private final PaymentCheckoutStore checkouts;
    private final SubscriptionRepository subscriptions;
    private final SubscriptionPaymentGateway gateway;
    private final MillScope scope;
    private final TransactionTemplate transactions;
    private final ConfirmedSubscriptionPaymentService confirmedPayments;

    public void handle(VerifiedPaymentNotification notification) {
        if(visitorPurchases.handle(notification))return;
        if(notification.checkoutKey()==null)return; // Authenticated, unrelated provider event.
        var routed=checkouts.find(notification.checkoutKey());
        if(routed.isEmpty())return;
        var route=routed.get();
        scope.run(route.millId(),()->transactions.executeWithoutResult(tx -> {
            var subscription=subscriptions.findByIdForUpdate(new SubscriptionId(route.subscriptionId())).orElseThrow(PaymentGatewayException::new);
            if(checkouts.processed(notification.eventId()))return;
            var intent=checkouts.find(route.key()).orElseThrow(PaymentGatewayException::new);
            String sessionId=notification.checkoutEvent()?notification.objectId():intent.sessionId();
            if(sessionId==null)throw new PaymentGatewayException(); // Retry after checkout binding is committed.
            var session=gateway.retrieve(intent,sessionId);
            intent=checkouts.save(intent.linked(session));
            if("expired".equals(session.status()) && subscription.getStatus()==SubscriptionStatus.PENDING_PAYMENT) {
                subscription.endConfirmed(SubscriptionStatus.EXPIRED,Instant.now()); subscriptions.save(subscription);
            } else if(session.subscriptionReference()!=null && subscription.getStatus().reservesCurrentSlot()) {
                // Read current provider state instead of trusting delivery order or a browser redirect.
                var payment=gateway.snapshot(intent,subscription.getContract(),session.subscriptionReference());
                if(!notification.checkoutEvent() && !payment.subscriptionReference().equals(notification.objectId()))throw new PaymentGatewayException();
                confirmedPayments.apply(subscription,payment,Instant.now());
                subscriptions.save(subscription);
            }
            checkouts.markProcessed(notification.eventId(),route.key());
        }));
    }
}
