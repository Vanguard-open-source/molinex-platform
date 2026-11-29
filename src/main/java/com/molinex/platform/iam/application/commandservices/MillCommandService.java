package com.molinex.platform.iam.application.commandservices;
import com.molinex.platform.iam.domain.model.aggregates.Mill;
import com.molinex.platform.iam.domain.model.commands.*;
import com.molinex.platform.shared.application.result.*;
public interface MillCommandService {
    Result<RegisteredMillOwner, ApplicationError> handle(RegisterMillOwnerCommand command);
    Result<Mill, ApplicationError> handle(CreateMillCommand command);
}

