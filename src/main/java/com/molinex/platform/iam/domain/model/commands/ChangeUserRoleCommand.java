package com.molinex.platform.iam.domain.model.commands;

import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;

public record ChangeUserRoleCommand(UserId userId, Role role) {
    public ChangeUserRoleCommand {
        if (userId == null) throw new IllegalArgumentException("validation.user-id.required");
        if (role == null) throw new IllegalArgumentException("validation.user.role.required");
    }
}

