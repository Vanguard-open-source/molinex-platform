package com.molinex.platform.iam.domain.model.commands;

import com.molinex.platform.iam.domain.model.valueobjects.*;

public record RegisterMillOwnerCommand(String email, String password, String fullName, String millName, String companyName) {
    public RegisterMillOwnerCommand {
        new RegisterUserCommand(email, password, fullName, Role.ADMINISTRATOR);
        new MillName(millName);
        new CompanyName(companyName);
    }
}

