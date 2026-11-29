package com.molinex.platform.shared.application.tenancy;

import java.util.Optional;

public interface CurrentMillProvider {
    Optional<Long> currentMillId();

    default long requireMillId() {
        return currentMillId().orElseThrow(() -> new IllegalStateException("validation.mill.context.required"));
    }
}

