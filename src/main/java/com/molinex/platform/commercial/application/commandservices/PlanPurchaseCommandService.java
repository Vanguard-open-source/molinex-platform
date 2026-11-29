package com.molinex.platform.commercial.application.commandservices;
import com.molinex.platform.commercial.domain.model.aggregates.PlanPurchase;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.HostedCheckout;
import com.molinex.platform.shared.application.result.*;
public interface PlanPurchaseCommandService {
 Result<PlanPurchase,ApplicationError> handle(StartPlanPurchaseCommand command);
 Result<HostedCheckout,ApplicationError> handle(CreatePlanPurchaseCheckoutCommand command);
 Result<PlanPurchase,ApplicationError> handle(CancelPlanPurchaseCommand command);
}
