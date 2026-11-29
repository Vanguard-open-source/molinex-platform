package com.molinex.platform.iam.interfaces.rest.transform;

import com.molinex.platform.iam.domain.model.commands.RegisterUserCommand;
import com.molinex.platform.iam.interfaces.rest.resources.RegisterUserResource;

public final class RegisterUserCommandFromResourceAssembler {
    private RegisterUserCommandFromResourceAssembler() {}
    public static RegisterUserCommand toCommandFromResource(RegisterUserResource resource) {
        return new RegisterUserCommand(resource.email(), resource.password(), resource.fullName(), resource.role());
    }
}

