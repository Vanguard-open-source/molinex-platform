package com.molinex.platform.commercial.domain.model.valueobjects;
public record ExternalSubscriptionReference(String value) {
    public ExternalSubscriptionReference {
        if (value == null || value.isBlank() || value.length() > 255 || value.chars().anyMatch(Character::isWhitespace))
            throw new IllegalArgumentException("validation.subscription.external-reference.valid");
    }
}

