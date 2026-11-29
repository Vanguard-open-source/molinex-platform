package com.molinex.platform.iam.domain.model.commands;

import com.molinex.platform.iam.domain.model.valueobjects.*;

public record CreateMillCommand(UserId ownerId, String name, String companyName) {
    public CreateMillCommand {
        if (ownerId == null) throw new IllegalArgumentException("validation.user.id.positive");
        new MillName(name);
        new CompanyName(companyName);
    }
}

