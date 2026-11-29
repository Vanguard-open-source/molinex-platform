package com.molinex.platform.iam.domain.model.commands;

import com.molinex.platform.iam.domain.model.valueobjects.EmailAddress;
import com.molinex.platform.iam.domain.model.valueobjects.Role;
import com.molinex.platform.iam.domain.model.valueobjects.UserProfile;
import java.nio.charset.StandardCharsets;

public record RegisterUserCommand(String email, String password, String fullName, Role role) {
    public RegisterUserCommand {
        new EmailAddress(email);
        new UserProfile(fullName);
        if (password == null || password.isBlank())
            throw new IllegalArgumentException("validation.user.password.required");
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("validation.user.password.byte-length");
        if (role == null) throw new IllegalArgumentException("validation.user.role.required");
    }
}

