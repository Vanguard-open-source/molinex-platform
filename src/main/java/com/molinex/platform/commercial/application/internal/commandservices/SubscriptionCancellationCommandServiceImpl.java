package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCancellationCommandService;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.*;
import com.molinex.platform.commercial.domain.model.commands.ScheduleSubscriptionCancellationCommand;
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
public class SubscriptionCancellationCommandServiceImpl implements SubscriptionCancellationCommandService {
    private final SubscriptionRepository subscriptions;
    private final PaymentCheckoutStore checkouts;
    private final SubscriptionPaymentGateway gateway;
    private final ConfirmedSubscriptionPaymentService confirmedPayments;
    private final CurrentMillProvider mill;
    private final TransactionTemplate transactions;
    public Result<SubscriptionId,ApplicationError> handle(ScheduleSubscriptionCancellationCommand command) {
        try { return transactions.execute(tx -> {
            var found=subscriptions.findByIdForUpdate(command.subscriptionId());
            if(found.isEmpty())return Result.failure(ApplicationError.notFound("Subscription",command.subscriptionId().value().toString()));
            var subscription=found.get();
            if(subscription.getExternalReference()==null || (subscription.getStatus()!=SubscriptionStatus.ACTIVE && subscription.getStatus()!=SubscriptionStatus.PAST_DUE))
                return Result.failure(ApplicationError.businessRuleViolation("Subscription","validation.subscription.cancel.paid-only"));
            var intent=checkouts.find(mill.requireMillId(),command.subscriptionId().value()).orElseThrow(PaymentGatewayException::new);
            var payment=gateway.scheduleCancellation(intent,subscription.getContract(),subscription.getExternalReference().value());
            if(payment.cancellationEffectiveAt()==null || !subscription.getExternalReference().value().equals(payment.subscriptionReference()))throw new PaymentGatewayException();
            confirmedPayments.apply(subscription,payment,Instant.now());
            subscriptions.save(subscription);
            return Result.success(subscription.getId());
        }); } catch(PaymentGatewayException ex) {
            return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment service is unavailable","error.payment-unavailable.message"));
        }
    }
}
