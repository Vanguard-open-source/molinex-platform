package com.molinex.platform.commercial.application.commandservices;
import com.molinex.platform.commercial.domain.model.commands.*;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import com.molinex.platform.shared.application.result.*;
public interface SubscriptionCommandService {
    Result<SubscriptionId, ApplicationError> handle(RequestSubscriptionCommand command);
    Result<SubscriptionId, ApplicationError> handle(CancelPendingSubscriptionCommand command);
}

