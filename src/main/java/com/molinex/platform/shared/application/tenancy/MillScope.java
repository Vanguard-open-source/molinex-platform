package com.molinex.platform.shared.application.tenancy;

import java.util.function.Supplier;

/** Runs a trusted application task in a mill scope; HTTP membership is validated by IAM first. */
public interface MillScope {
    <T> T call(long millId, Supplier<T> task);
    default void run(long millId, Runnable task) {
        call(millId, () -> { task.run(); return null; });
    }
}

