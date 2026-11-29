package com.molinex.platform.assets.domain.model.valueobjects;

import java.time.Instant;
import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;

public record TechnicianReference(
        Long principalId,
        String displayName
) {
    public TechnicianReference {
        if (displayName != null && displayName.length() > 150)
            throw new IllegalArgumentException("validation.technician-reference.display-name.length");
        if (principalId == null || principalId <= 0 || displayName == null || displayName.isBlank())
            throw new IllegalArgumentException("validation.technician-reference.required");
    }
}
