package com.molinex.platform.iam.domain.model.queries;

import com.molinex.platform.iam.domain.model.valueobjects.UserId;

public record GetUserByIdQuery(UserId userId) {
    public GetUserByIdQuery {
        if (userId == null) throw new IllegalArgumentException("validation.user-id.required");
    }
}

