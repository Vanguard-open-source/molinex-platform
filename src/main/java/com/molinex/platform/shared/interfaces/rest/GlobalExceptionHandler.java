package com.molinex.platform.shared.interfaces.rest;

import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.text.MessageFormat;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String MESSAGES_BASENAME = "messages";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult().getFieldErrors();
        var prefix = resolveMessageOrDefault("validation.field.prefix", "Field");
        var details = errors.stream()
                .map(error -> "%s %s: %s".formatted(prefix, error.getField(), error.getDefaultMessage()))
                .reduce((a, b) -> a + "; " + b)
                .orElse(resolveMessageOrDefault("validation.request.failed", "Request validation failed"));
        var invalidParams = errors.stream().map(error -> Map.of(
                "field", error.getField(),
                "message", error.getDefaultMessage() != null ? error.getDefaultMessage()
                        : resolveMessageOrDefault("validation.value.invalid", "Invalid value"))).toList();
        var problem = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(
                ApplicationError.validationError("request-body", details));
        if (!invalidParams.isEmpty()) problem.setProperty("invalidParams", invalidParams);
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.validationError("request-argument",
                        ex.getMessage() != null ? ex.getMessage() : "validation.request.failed"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(ResponseStatusException ex) {
        var key = "error.http-" + ex.getStatusCode().value() + ".message";
        var detail = resolveMessageOrDefault(key, ex.getReason() == null
                ? "The request could not be completed" : ex.getReason());
        var problem = ProblemDetail.forStatusAndDetail(ex.getStatusCode(), detail);
        problem.setProperty("code", "HTTP_" + ex.getStatusCode().value());
        return ResponseEntity.status(ex.getStatusCode()).headers(ex.getHeaders()).body(problem);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class})
    public ResponseEntity<ProblemDetail> handleMalformedRequest(Exception ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.validationError("request", "validation.request.malformed"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleMissingRoute(NoResourceFoundException ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.notFound("Route", ex.getResourcePath()));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedMethod(HttpRequestMethodNotSupportedException ex) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED,
                resolveMessageOrDefault("error.http-405.message", "HTTP method is not supported for this resource"));
        problem.setProperty("code", "HTTP_405");
        return ResponseEntity.status(405)
                .allow(ex.getSupportedHttpMethods() == null ? new HttpMethod[0] : ex.getSupportedHttpMethods().toArray(HttpMethod[]::new))
                .body(problem);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ProblemDetail> handleConflict(Exception ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.conflict("Resource", "error.persistence-conflict.message"));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(org.springframework.security.access.AccessDeniedException ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                new ApplicationError("AUTHORIZATION_ERROR", "You do not have permission to perform this operation."));
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(org.springframework.security.core.AuthenticationException ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                new ApplicationError("AUTHENTICATION_REQUIRED", "A valid bearer token is required."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleException(Exception ex) {
        return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(
                ApplicationError.unexpected("global-exception-handler", "error.operation-unconfirmed.message"));
    }

    private String resolveMessageOrDefault(String key, String fallback, Object... args) {
        var locale = LocaleContextHolder.getLocale();
        try {
            var bundle = ResourceBundle.getBundle(MESSAGES_BASENAME, locale,
                    ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
            if (bundle.containsKey(key))
                return new MessageFormat(bundle.getString(key), locale).format(args);
        } catch (MissingResourceException ignored) {
            // Preserve the supplied fallback as described in the guide.
        }
        return fallback;
    }
}
