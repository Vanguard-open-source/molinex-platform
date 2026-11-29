package com.molinex.platform.shared.interfaces.rest.transform;

import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.application.result.Result;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import java.util.function.Function;

@NullMarked
public final class ResponseEntityAssembler {
    private ResponseEntityAssembler() {}

    public static <T, R> ResponseEntity<?> toResponseEntityFromResult(
            Result<T, ApplicationError> result, Function<T, R> resource, HttpStatusCode successStatus) {
        return switch (result) {
            case Result.Success<T, ApplicationError> success ->
                    new ResponseEntity<>(resource.apply(success.value()), successStatus);
            case Result.Failure<T, ApplicationError> failure ->
                    ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(failure.error());
        };
    }

    /** Preserves the Location header on creation without evaluating success callbacks after failure. */
    public static <T, R> ResponseEntity<?> toResponseEntityFromResult(
            Result<T, ApplicationError> result, Function<T, R> resource,
            HttpStatusCode successStatus, Function<T, URI> location) {
        return switch (result) {
            case Result.Success<T, ApplicationError> success -> ResponseEntity.status(successStatus)
                    .location(location.apply(success.value())).body(resource.apply(success.value()));
            case Result.Failure<T, ApplicationError> failure ->
                    ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(failure.error());
        };
    }
}
