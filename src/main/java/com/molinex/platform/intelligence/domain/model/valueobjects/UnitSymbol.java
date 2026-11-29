package com.molinex.platform.intelligence.domain.model.valueobjects;
public record UnitSymbol(String value) {
    public UnitSymbol {
        if (value == null || value.isBlank() || value.length() > 30) throw new IllegalArgumentException("validation.unit-symbol.invalid");
        value = value.trim();
    }
}

