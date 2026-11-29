package com.molinex.platform.iam.domain.model.valueobjects;

/** Access assigned to one mill. This value has no independent business identity. */
public record MillMembership(MillId millId, Role role) {
    public MillMembership {
        if (millId == null) throw new IllegalArgumentException("validation.mill.id.positive");
        if (role == null) throw new IllegalArgumentException("validation.user.role.required");
    }
}

