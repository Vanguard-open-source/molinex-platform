package com.molinex.platform.iam.domain.model.valueobjects;

public record MillId(Long value) {
    public MillId {
        if (value == null || value <= 0) throw new IllegalArgumentException("validation.mill.id.positive");
    }
}

