package com.molinex.platform.iam.domain.model.valueobjects;

public record CompanyName(String value) {
    public CompanyName {
        if (value == null || value.isBlank() || value.length() > 150)
            throw new IllegalArgumentException("validation.mill.company-name.valid");
        value = value.trim();
    }
}

