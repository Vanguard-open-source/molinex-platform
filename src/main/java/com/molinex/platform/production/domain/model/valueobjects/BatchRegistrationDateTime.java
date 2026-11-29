package com.molinex.platform.production.domain.model.valueobjects;

import java.time.Instant;

public record BatchRegistrationDateTime(Instant value) {

    public BatchRegistrationDateTime {
        if (value == null) throw new IllegalArgumentException("validation.production-batch.registered-at.required");
    }
}
