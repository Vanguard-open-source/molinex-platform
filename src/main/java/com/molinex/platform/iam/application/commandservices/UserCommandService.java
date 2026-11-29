package com.molinex.platform.iam.application.commandservices;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.domain.model.commands.ChangeUserRoleCommand;
import com.molinex.platform.iam.domain.model.commands.RegisterUserCommand;
import com.molinex.platform.iam.domain.model.commands.UpdateUserProfileCommand;
import com.molinex.platform.iam.domain.model.commands.GrantMillMembershipCommand;
import com.molinex.platform.iam.domain.model.commands.RevokeMillMembershipCommand;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;

public interface UserCommandService {
    Result<User, ApplicationError> handle(GrantMillMembershipCommand command);
    Result<UserId, ApplicationError> handle(RevokeMillMembershipCommand command);
    Result<User, ApplicationError> handle(RegisterUserCommand command);
    Result<User, ApplicationError> handle(ChangeUserRoleCommand command);
    Result<User, ApplicationError> handle(UpdateUserProfileCommand command);
}

