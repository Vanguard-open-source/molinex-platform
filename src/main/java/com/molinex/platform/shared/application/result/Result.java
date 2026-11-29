package com.molinex.platform.shared.application.result;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** Sealed success/failure railway following the Java guide. */
public sealed interface Result<T, E> {
    record Success<T, E>(T value) implements Result<T, E> {
        public Success { Objects.requireNonNull(value); }
    }
    record Failure<T, E>(E error) implements Result<T, E> {
        public Failure { Objects.requireNonNull(error); }
    }
    static <T, E> Result<T, E> success(T value) { return new Success<>(value); }
    static <T, E> Result<T, E> failure(E error) { return new Failure<>(error); }
    default boolean isSuccess() { return this instanceof Success; }
    default boolean isFailure() { return this instanceof Failure; }
    default Optional<T> toOptional() {
        return switch (this) {
            case Success<T, E> s -> Optional.of(s.value());
            case Failure<T, E> f -> Optional.empty();
        };
    }
    default T getOrElse(T fallback) {
        return switch (this) {
            case Success<T, E> s -> s.value();
            case Failure<T, E> f -> fallback;
        };
    }
    default <T2> Result<T2, E> map(Function<T, T2> function) {
        return switch (this) {
            case Success<T, E> s -> Result.success(function.apply(s.value()));
            case Failure<T, E> f -> Result.failure(f.error());
        };
    }
    default <T2> Result<T2, E> flatMap(Function<T, Result<T2, E>> function) {
        return switch (this) {
            case Success<T, E> s -> function.apply(s.value());
            case Failure<T, E> f -> Result.failure(f.error());
        };
    }
    default <E2> Result<T, E2> mapError(Function<E, E2> function) {
        return switch (this) {
            case Success<T, E> s -> Result.success(s.value());
            case Failure<T, E> f -> Result.failure(function.apply(f.error()));
        };
    }
    default Result<T, E> recover(Function<E, Result<T, E>> function) {
        return switch (this) {
            case Success<T, E> s -> this;
            case Failure<T, E> f -> function.apply(f.error());
        };
    }
    /** Compatibility with contexts that have not yet adopted composition. */
    default @Nullable T value() { return toOptional().orElse(null); }
    default @Nullable E error() {
        return switch (this) {
            case Success<T, E> s -> null;
            case Failure<T, E> f -> f.error();
        };
    }
}
