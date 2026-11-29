package com.molinex.platform.iam.domain.model.commands;
import com.molinex.platform.iam.domain.model.valueobjects.UserId;
public record RevokeMillMembershipCommand(UserId userId) {
    public RevokeMillMembershipCommand {
        if (userId == null) throw new IllegalArgumentException("validation.user.id.positive");
    }
}

