package com.molinex.platform.iam.application.commandservices;
import com.molinex.platform.iam.domain.model.commands.RegisterPaidMillOwnerCommand;
import com.molinex.platform.shared.application.result.*;
public interface PaidOwnerRegistrationCommandService { Result<RegisteredMillOwner,ApplicationError> handle(RegisterPaidMillOwnerCommand command); }
