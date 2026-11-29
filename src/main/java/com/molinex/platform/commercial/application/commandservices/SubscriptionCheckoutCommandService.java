package com.molinex.platform.commercial.application.commandservices;
import com.molinex.platform.commercial.application.internal.outboundservices.payments.HostedCheckout;
import com.molinex.platform.commercial.domain.model.commands.CreateSubscriptionCheckoutCommand;
import com.molinex.platform.shared.application.result.*;
public interface SubscriptionCheckoutCommandService {
    Result<HostedCheckout,ApplicationError> handle(CreateSubscriptionCheckoutCommand command);
}
