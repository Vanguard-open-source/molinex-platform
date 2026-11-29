package com.molinex.platform.commercial.application.commandservices;
import com.molinex.platform.commercial.domain.model.commands.ScheduleSubscriptionCancellationCommand;
import com.molinex.platform.commercial.domain.model.valueobjects.SubscriptionId;
import com.molinex.platform.shared.application.result.*;
public interface SubscriptionCancellationCommandService {
    Result<SubscriptionId,ApplicationError> handle(ScheduleSubscriptionCancellationCommand command);
}
