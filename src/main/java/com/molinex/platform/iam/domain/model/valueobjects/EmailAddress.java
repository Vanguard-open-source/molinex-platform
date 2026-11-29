package com.molinex.platform.iam.domain.model.valueobjects;

public record EmailAddress(
        String value
) {
    public EmailAddress {
        if (value != null && value.length() > 254)
            throw new IllegalArgumentException("validation.email-address.length");
        if (value == null || !value.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
            throw new IllegalArgumentException("validation.email-address.invalid");
    }
}
