package com.molinex.platform.intelligence.domain.model.valueobjects;
public record VariableName(String value) {
    public VariableName {
        if (value == null || value.isBlank() || value.length() > 100) throw new IllegalArgumentException("validation.variable-name.invalid");
        value = value.trim();
    }
}

