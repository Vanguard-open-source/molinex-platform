package com.molinex.platform.iam.domain.model.commands;
import com.molinex.platform.iam.domain.model.valueobjects.*;
public record GrantMillMembershipCommand(String email, Role role) {
    public GrantMillMembershipCommand {
        new EmailAddress(email);
        if (role == null) throw new IllegalArgumentException("validation.user.role.required");
    }
}

