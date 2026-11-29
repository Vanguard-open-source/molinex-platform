package com.molinex.platform.iam.domain.model.commands;

public record AuthenticateUserCommand(
        String email,
        String password,
        Long millId
) {
    public AuthenticateUserCommand(String email, String password) { this(email, password, null); }
}
