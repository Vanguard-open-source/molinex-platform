package com.molinex.platform.iam.domain.model.valueobjects;

public record UserProfile(
        String fullName
) {
    public UserProfile {
        if (fullName != null && fullName.length() > 150)
            throw new IllegalArgumentException("validation.user-profile.full-name.length");
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("validation.user-profile.full-name.required");
    }
}
