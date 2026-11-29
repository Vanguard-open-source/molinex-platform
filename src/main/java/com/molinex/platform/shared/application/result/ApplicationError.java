package com.molinex.platform.shared.application.result;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Application error contract from the guide: stable code, fallback message and optional context. */
public record ApplicationError(String code, String message, @Nullable String details, @Nullable ErrorType type) {
    public ApplicationError(String code, String message, @Nullable String details) {
        this(code, message, details, null);
    }

    /** Keeps the status category used by controllers during the migration. */
    public ApplicationError(String code, String message, ErrorType type) {
        this(code, message, null, type);
    }

    public ApplicationError(String code, String message) {
        this(code, message, null, null);
    }

    public static ApplicationError validationError(String fieldOrConcept, String reason) {
        return new ApplicationError("VALIDATION_ERROR",
                "Validation failed: %s".formatted(fieldOrConcept), reason, ErrorType.VALIDATION);
    }

    public static ApplicationError notFound(String resourceType, String identifier) {
        return new ApplicationError("%s_NOT_FOUND".formatted(resourceType.toUpperCase(Locale.ROOT)),
                "%s not found: %s".formatted(resourceType, identifier), null, ErrorType.NOT_FOUND);
    }

    public static ApplicationError businessRuleViolation(String rule, String reason) {
        return new ApplicationError("BUSINESS_RULE_VIOLATION",
                "Business rule violation: %s".formatted(rule), reason);
    }

    public static ApplicationError conflict(String resource, String reason) {
        return new ApplicationError("%s_CONFLICT".formatted(resource.toUpperCase(Locale.ROOT)),
                "Conflict with %s".formatted(resource), reason, ErrorType.CONFLICT);
    }

    public static ApplicationError unexpected(String context, String reason) {
        return new ApplicationError("UNEXPECTED_ERROR",
                "Unexpected error in %s".formatted(context), reason, ErrorType.INTERNAL);
    }
}
