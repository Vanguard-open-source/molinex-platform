package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCheckoutCommandService;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.commands.CreateSubscriptionCheckoutCommand;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.SubscriptionRepository;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
import java.time.Instant;

@Service @RequiredArgsConstructor @PreAuthorize("hasRole('ADMINISTRATOR')")
public class SubscriptionCheckoutCommandServiceImpl implements SubscriptionCheckoutCommandService {
    private final SubscriptionRepository subscriptions;
    private final PaymentCheckoutStore checkouts;
    private final SubscriptionPaymentGateway gateway;
    private final CurrentMillProvider mill;
    private final TransactionTemplate transactions;

    public Result<HostedCheckout,ApplicationError> handle(CreateSubscriptionCheckoutCommand command) {
        try {
            // Commit an immutable key before making a request whose outcome could be lost on timeout.
            Result<PaymentCheckout,ApplicationError> reserved=transactions.execute(tx -> {
                var existing=subscriptions.findByIdForUpdate(command.subscriptionId());
                if(existing.isEmpty())return Result.failure(ApplicationError.notFound("Subscription",command.subscriptionId().value().toString()));
                if(existing.get().getStatus()!=SubscriptionStatus.PENDING_PAYMENT)return invalidState();
                gateway.requireAvailable();
                var intent=checkouts.find(mill.requireMillId(),command.subscriptionId().value())
                        .orElseGet(()->checkouts.save(PaymentCheckout.intent(mill.requireMillId(),command.subscriptionId().value())));
                return Result.success(intent);
            });
            return reserved.flatMap(intent -> transactions.execute(tx -> {
                var existing=subscriptions.findByIdForUpdate(command.subscriptionId()).orElseThrow();
                if(existing.getStatus()!=SubscriptionStatus.PENDING_PAYMENT)return invalidState();
                var latest=checkouts.find(intent.key()).orElseThrow();
                var session=resolve(latest,existing.getContract());
                checkouts.save(latest.linked(session));
                if("expired".equals(session.status())) {
                    existing.endConfirmed(SubscriptionStatus.EXPIRED,Instant.now()); subscriptions.save(existing);
                    return invalidState();
                }
                if(!"open".equals(session.status()))return invalidState();
                return Result.success(session);
            }));
        } catch(PaymentGatewayException ex) { return unavailable(); }
    }
    private HostedCheckout resolve(PaymentCheckout intent,PlanContract contract) {
        if(intent.sessionId()!=null)return gateway.retrieve(intent,intent.sessionId());
        // Stripe retains idempotency keys for at least 24h. Do not create a second session after that window.
        if(intent.createdAt().plusSeconds(20*3600).isBefore(Instant.now()))throw new PaymentGatewayException();
        return gateway.create(intent,contract);
    }
    private <T> Result<T,ApplicationError> invalidState() {
        return Result.failure(ApplicationError.businessRuleViolation("Checkout","validation.checkout.pending-open"));
    }
    private <T> Result<T,ApplicationError> unavailable() {
        return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment service is unavailable","error.payment-unavailable.message"));
    }
}
