package com.molinex.platform.shared.infrastructure.tenancy;

import com.molinex.platform.shared.application.tenancy.CurrentMillProvider;
import com.molinex.platform.shared.application.tenancy.MillScope;
import org.springframework.stereotype.Component;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class MillScopeService implements CurrentMillProvider, MillScope {
    @Override public Optional<Long> currentMillId() { return MillContext.current(); }
    @Override public <T> T call(long millId, Supplier<T> task) {
        try (var ignored = MillContext.open(millId)) { return task.get(); }
    }
}

