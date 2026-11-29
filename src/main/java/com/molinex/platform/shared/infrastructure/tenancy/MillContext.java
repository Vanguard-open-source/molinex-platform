package com.molinex.platform.shared.infrastructure.tenancy;

import java.util.Optional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public final class MillContext {
    private static final ThreadLocal<Long> CURRENT = new ThreadLocal<>();
    private MillContext() {}

    public static Optional<Long> current() { return Optional.ofNullable(CURRENT.get()); }

    public static Scope open(Long millId) {
        if (millId != null && millId <= 0) throw new IllegalArgumentException("validation.mill.id.positive");
        Long previous = CURRENT.get();
        if (!java.util.Objects.equals(previous, millId) && TransactionSynchronizationManager.isActualTransactionActive())
            throw new IllegalStateException("A mill scope cannot change inside an active transaction");
        if (millId == null) CURRENT.remove(); else CURRENT.set(millId);
        return () -> { if (previous == null) CURRENT.remove(); else CURRENT.set(previous); };
    }

    public interface Scope extends AutoCloseable {
        @Override void close();
    }
}

