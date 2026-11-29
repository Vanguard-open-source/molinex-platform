package com.molinex.platform.iam.domain.model.valueobjects;

public record MillName(String value) {
    public MillName {
        if (value == null || value.isBlank() || value.length() > 150)
            throw new IllegalArgumentException("validation.mill.name.valid");
        value = value.trim();
    }
}

