package com.molinex.platform.shared;

import com.molinex.platform.shared.application.result.ErrorType;
import com.molinex.platform.shared.application.result.Result;
import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.net.URI;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class ResultRailwayTests {
    @Test
    void successfulStepsComposeAndExposeTheirFinalValue() {
        Result<Integer, String> result = Result.<Integer, String>success(2)
                .map(value -> value + 1).flatMap(value -> Result.success(value * 3));
        assertInstanceOf(Result.Success.class, result);
        assertEquals(9, result.getOrElse(0));
        assertEquals(9, result.toOptional().orElseThrow());
        assertFalse(result.isFailure());
    }

    @Test
    void failureSkipsAllLaterSuccessStepsAndPreservesItsError() {
        var calls = new AtomicInteger();
        Result<Integer, String> result = Result.<Integer, String>failure("original")
                .map(value -> { calls.incrementAndGet(); return value + 1; })
                .flatMap(value -> { calls.incrementAndGet(); return Result.success(value * 2); });
        assertInstanceOf(Result.Failure.class, result);
        assertEquals("original", result.error());
        assertEquals(0, calls.get());
        assertTrue(result.toOptional().isEmpty());
        assertEquals(7, result.getOrElse(7));
    }

    @Test
    void mapErrorChangesOnlyTheFailureChannel() {
        var calls = new AtomicInteger();
        Result<Integer, Integer> success = Result.<Integer, String>success(4)
                .mapError(error -> { calls.incrementAndGet(); return error.length(); });
        assertEquals(4, success.value());
        assertEquals(0, calls.get());
        var failure = Result.<Integer, String>failure("error").mapError(String::length);
        assertEquals(5, failure.error());
    }

    @Test
    void recoveryRunsOnlyForAFailure() {
        Result<Integer, String> success = Result.success(4);
        assertSame(success, success.recover(error -> fail("Success must not invoke recovery")));
        var recovered = Result.<Integer, String>failure("temporary").recover(error -> Result.success(8));
        assertEquals(8, recovered.value());
    }

    @Test
    void creationResponseIncludesTheResourceAndItsLocation() {
        Result<Integer, ApplicationError> success = Result.success(42);
        var response = ResponseEntityAssembler.toResponseEntityFromResult(success,
                value -> "Item " + value, HttpStatus.CREATED,
                value -> URI.create("/api/v1/items/" + value));
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("Item 42", response.getBody());
        assertEquals(URI.create("/api/v1/items/42"), response.getHeaders().getLocation());
    }

    @Test
    void problemDetailsPreserveTheStatusCategoryUsedByExistingCallers() {
        var error = new ApplicationError("batch-code-conflict", "Batch code already exists", ErrorType.CONFLICT);
        var response = ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(error);
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        var problem = response.getBody();
        assertNotNull(problem);
        assertEquals("Batch code already exists", problem.getDetail());
        assertEquals("batch-code-conflict", problem.getProperties().get("code"));
    }

    @Test
    void errorResponsesDoNotEvaluateResourceOrLocationCallbacks() {
        Result<Integer, ApplicationError> failure = Result.failure(ApplicationError.notFound("Item", "42"));
        var response = ResponseEntityAssembler.toResponseEntityFromResult(failure,
                value -> fail("Must not assemble a failed resource"), HttpStatus.CREATED,
                value -> fail("Must not build a location after failure"));
        assertEquals(404, response.getStatusCode().value());
        assertNull(response.getHeaders().getLocation());
        assertThrows(NullPointerException.class, () -> Result.success(null));
        assertThrows(NullPointerException.class, () -> Result.failure(null));
    }
}
