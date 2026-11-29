package com.molinex.platform.commercial.application.internal.commandservices;
import com.molinex.platform.commercial.application.commandservices.SubscriptionCommandService;
import com.molinex.platform.commercial.domain.model.aggregates.Subscription;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.domain.model.valueobjects.*;
import com.molinex.platform.commercial.domain.repositories.*;
import com.molinex.platform.shared.application.result.*;
import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import lombok.RequiredArgsConstructor;
import java.time.Instant;

@Service @RequiredArgsConstructor @PreAuthorize("hasRole('ADMINISTRATOR')")
public class SubscriptionCommandServiceImpl implements SubscriptionCommandService {
    private final SubscriptionPlanRepository plans;
    private final SubscriptionRepository subscriptions;
    private final CurrentMillProvider currentMill;
    private final TransactionTemplate transactions;
    private final PendingCheckoutCancellationService checkoutCancellation;

    public Result<SubscriptionId, ApplicationError> handle(RequestSubscriptionCommand command) {
        try {
            return transactions.execute(status -> {
                if (subscriptions.findCurrent().isPresent())
                    return Result.failure(ApplicationError.conflict("Subscription", "error.subscription-current-conflict.message"));
                var selected = plans.findByCode(command.planCode());
                if (selected.isEmpty()) return Result.failure(ApplicationError.notFound("Plan", command.planCode().name()));
                var plan = selected.get();
                if (plan.price().isEmpty())
                    return Result.failure(ApplicationError.businessRuleViolation("PlanPrice", "validation.plan.price.quote-required"));
                var contract = new PlanContract(plan.code(), plan.price().orElseThrow(), plan.features());
                var subscription = Subscription.request(new SubscribedMillId(currentMill.requireMillId()), contract, Instant.now());
                return Result.success(subscriptions.save(subscription).getId());
            });
        } catch (DataIntegrityViolationException ex) {
            return Result.failure(ApplicationError.conflict("Subscription", "error.subscription-current-conflict.message"));
        }
    }

    public Result<SubscriptionId, ApplicationError> handle(CancelPendingSubscriptionCommand command) {
        try { return transactions.execute(status -> {
            var existing = subscriptions.findByIdForUpdate(command.subscriptionId());
            if (existing.isEmpty()) return Result.failure(ApplicationError.notFound("Subscription", command.subscriptionId().value().toString()));
            var subscription = existing.get();
            if (subscription.getStatus() != SubscriptionStatus.PENDING_PAYMENT)
                return Result.failure(ApplicationError.businessRuleViolation("Subscription", "validation.subscription.cancel.pending-only"));
            if (!checkoutCancellation.expireBeforeCancellation(subscription))
                return Result.failure(ApplicationError.businessRuleViolation("Checkout", "validation.checkout.already-completed"));
            subscription.cancelPending(Instant.now());
            subscriptions.save(subscription);
            return Result.success(subscription.getId());
        }); } catch(com.molinex.platform.commercial.application.internal.outboundservices.payments.PaymentGatewayException ex) {
            return Result.failure(new ApplicationError("PAYMENT_UNAVAILABLE","Payment service is unavailable","error.payment-unavailable.message"));
        }
    }
}

