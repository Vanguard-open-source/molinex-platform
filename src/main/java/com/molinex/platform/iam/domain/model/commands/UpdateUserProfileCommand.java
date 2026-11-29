package com.molinex.platform.iam.domain.model.commands;

import com.molinex.platform.iam.domain.model.valueobjects.UserId;
import com.molinex.platform.iam.domain.model.valueobjects.UserProfile;

public record UpdateUserProfileCommand(UserId userId, String fullName) {
    public UpdateUserProfileCommand {
        if (userId == null) throw new IllegalArgumentException("validation.user-id.required");
        new UserProfile(fullName);
    }
}

