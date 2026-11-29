package com.molinex.platform.assets.domain.model.valueobjects;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

public record MachineModel(
        String value
) {
    public MachineModel {
        if (value != null && value.length() > 120)
            throw new IllegalArgumentException("Machine model must not exceed 120 characters");
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Machine model is required");
    }
}
