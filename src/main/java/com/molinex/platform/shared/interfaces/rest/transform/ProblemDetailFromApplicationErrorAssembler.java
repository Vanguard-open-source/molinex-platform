package com.molinex.platform.shared.interfaces.rest.transform;

import com.molinex.platform.shared.application.result.ApplicationError;
import org.jspecify.annotations.Nullable;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/** Maps application error codes to HTTP and resolves specific, family and fallback messages. */
public final class ProblemDetailFromApplicationErrorAssembler {
    private static final String MESSAGES_BASENAME = "messages";
    private static final String ERROR_TYPE_PREFIX = "/api/v1/errors/";

    private ProblemDetailFromApplicationErrorAssembler() {}

    public static ProblemDetail toProblemDetailFromApplicationError(ApplicationError error) {
        var status = toStatus(error);
        var details = toLocalizedDetailsOrOriginal(error.details());
        var problem = ProblemDetail.forStatusAndDetail(status, toLocalizedMessageFromApplicationError(error, details));
        problem.setType(toProblemTypeUri(error.code()));
        problem.setTitle(toProblemTitle(error.code(), status));
        problem.setProperty("code", error.code());
        if (details != null && !details.isBlank())
            problem.setProperty("details", details);
        return problem;
    }

    public static ResponseEntity<ProblemDetail> toResponseFromApplicationError(ApplicationError error) {
        var problem = toProblemDetailFromApplicationError(error);
        return ResponseEntity.status(problem.getStatus()).body(problem);
    }

    private static URI toProblemTypeUri(String code) {
        var slug = switch (code) {
            case "VALIDATION_ERROR" -> "validation-error";
            case "BUSINESS_RULE_VIOLATION" -> "business-rule-violation";
            case "UNEXPECTED_ERROR" -> "unexpected-error";
            case String s when s.endsWith("_NOT_FOUND") -> "not-found";
            case String s when s.endsWith("_CONFLICT") -> "conflict";
            default -> code.toLowerCase(Locale.ROOT).replace('_', '-');
        };
        return URI.create(ERROR_TYPE_PREFIX + slug);
    }

    private static String toProblemTitle(String code, HttpStatusCode status) {
        return switch (code) {
            case "VALIDATION_ERROR" -> "Validation Error";
            case "BUSINESS_RULE_VIOLATION" -> "Business Rule Violation";
            case String s when s.endsWith("_NOT_FOUND") -> "Resource Not Found";
            case String s when s.endsWith("_CONFLICT") -> "Resource Conflict";
            default -> status instanceof HttpStatus http ? http.getReasonPhrase() : "Error";
        };
    }

    private static String toLocalizedMessageFromApplicationError(ApplicationError error, @Nullable String details) {
        var specific = toLocalizedMessageOrNull(toSpecificMessageKeyFromErrorCode(error.code()),
                details, toEntityNameFromErrorCode(error.code()));
        if (specific != null) return specific;
        var familyKey = toMessageKeyFromErrorCode(error.code());
        if (error.type() != null && familyKey.equals("error.generic.message")) return error.message();
        var family = toLocalizedMessageOrNull(familyKey, details, toEntityNameFromErrorCode(error.code()));
        return family != null ? family : error.message();
    }

    /** Domain guards emit stable keys; language resolution belongs to the REST boundary. */
    private static @Nullable String toLocalizedDetailsOrOriginal(@Nullable String details) {
        if (details == null || !(details.startsWith("validation.") || details.startsWith("error."))) return details;
        var localized = toLocalizedMessageOrNull(details);
        return localized != null ? localized : details;
    }

    private static String toSpecificMessageKeyFromErrorCode(String code) {
        return "error.%s.message".formatted(code.toLowerCase(Locale.ROOT).replace('_', '-'));
    }

    private static String toMessageKeyFromErrorCode(String code) {
        return switch (code) {
            case "VALIDATION_ERROR" -> "error.validation.message";
            case "BUSINESS_RULE_VIOLATION" -> "error.business-rule.message";
            case "UNEXPECTED_ERROR" -> "error.unexpected.message";
            case String s when s.endsWith("_NOT_FOUND") -> "error.not-found.message";
            case String s when s.endsWith("_CONFLICT") -> "error.conflict.message";
            default -> "error.generic.message";
        };
    }

    private static String toEntityNameFromErrorCode(String code) {
        if (code.endsWith("_NOT_FOUND"))
            return code.substring(0, code.length() - "_NOT_FOUND".length()).toLowerCase(Locale.ROOT);
        if (code.endsWith("_CONFLICT"))
            return code.substring(0, code.length() - "_CONFLICT".length()).toLowerCase(Locale.ROOT);
        return "resource";
    }

    private static @Nullable String toLocalizedMessageOrNull(String key, Object... args) {
        var locale = LocaleContextHolder.getLocale();
        try {
            // Fall back to the English base bundle, not to the language of the host operating system.
            var bundle = ResourceBundle.getBundle(MESSAGES_BASENAME, locale,
                    ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
            if (!bundle.containsKey(key)) return null;
            return new MessageFormat(bundle.getString(key), locale).format(args);
        } catch (MissingResourceException ex) {
            return null;
        }
    }

    private static HttpStatusCode toStatus(ApplicationError error) {
        var type = error.type();
        if (type == null) {
            return toStatusFromErrorCode(error.code());
        }
        return switch (type) {
            case VALIDATION -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    public static HttpStatusCode toStatusFromErrorCode(String code) {
        return switch (code) {
            case "VALIDATION_ERROR" -> HttpStatus.BAD_REQUEST;
            case "AUTHENTICATION_ERROR", "AUTHENTICATION_REQUIRED" -> HttpStatus.UNAUTHORIZED;
            case "AUTHORIZATION_ERROR" -> HttpStatus.FORBIDDEN;
            case "BUSINESS_RULE_VIOLATION" -> HttpStatusCode.valueOf(422);
            case "PAYMENT_UNAVAILABLE" -> HttpStatus.SERVICE_UNAVAILABLE;
            case String s when s.endsWith("_NOT_FOUND") -> HttpStatus.NOT_FOUND;
            case String s when s.endsWith("_CONFLICT") -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
