package com.molinex.platform.iam.interfaces.rest.transform;

import com.molinex.platform.iam.domain.model.aggregates.User;
import com.molinex.platform.iam.interfaces.rest.resources.UserResource;

public final class UserResourceFromEntityAssembler {
    private UserResourceFromEntityAssembler() {}
    public static UserResource toResourceFromEntity(User user, Long millId) {
        return new UserResource(user.getId().value(), user.getEmail().value(),
                user.getProfile().fullName(), millId == null ? null : user.roleIn(new com.molinex.platform.iam.domain.model.valueobjects.MillId(millId)).orElse(null), user.getStatus(), millId);
    }
}

