package com.molinex.platform.shared;

import com.molinex.platform.shared.application.result.ApplicationError;
import com.molinex.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.*;

class GuideStyleI18nTests {
    @AfterEach
    void resetLocale() { LocaleContextHolder.resetLocaleContext(); }

    @Test
    void specificTranslationDependsOnTheErrorCodeRatherThanTheEnglishSentence() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("es"));
        var first = new ApplicationError("MACHINE_NOT_FOUND", "Machine not found");
        var reworded = new ApplicationError("MACHINE_NOT_FOUND", "This fallback sentence has changed");
        assertEquals("Máquina no encontrada", problem(first).getDetail());
        assertEquals(problem(first).getDetail(), problem(reworded).getDetail());
    }

    @Test
    void unknownSpecificCodeFallsBackToItsErrorFamily() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("es"));
        assertEquals("Recurso no encontrado",
                problem(ApplicationError.notFound("UnknownResource", "42")).getDetail());
        assertEquals(404, problem(ApplicationError.notFound("UnknownResource", "42")).getStatus());
    }

    @Test
    void validationDetailsRemainSeparateFromTheLocalizedMessage() {
        LocaleContextHolder.setLocale(Locale.forLanguageTag("es"));
        var error = ApplicationError.validationError("period", "Start must not follow end");
        var body = problem(error);
        assertEquals("Validación fallida", body.getDetail());
        assertEquals("Start must not follow end", body.getProperties().get("details"));
        assertEquals("VALIDATION_ERROR", body.getProperties().get("code"));
        assertEquals("Validation Error", body.getTitle());
    }

    @Test
    void mapsGuideErrorFamiliesAndPreservesSecurityStatuses() {
        for (var entry : java.util.Map.of(
                "VALIDATION_ERROR",400,"ITEM_NOT_FOUND",404,"ITEM_CONFLICT",409,
                "BUSINESS_RULE_VIOLATION",422,"AUTHENTICATION_REQUIRED",401,
                "AUTHORIZATION_ERROR",403,"UNEXPECTED_ERROR",500).entrySet()) {
            assertEquals(entry.getValue().intValue(),
                    problem(new ApplicationError(entry.getKey(),"Fallback")).getStatus());
        }
    }

    @Test
    void englishUsesTheBaseBundleEvenOnASpanishOperatingSystem() {
        var previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("es"));
            LocaleContextHolder.setLocale(Locale.ENGLISH);
            assertEquals("Machine not found",problem(new ApplicationError("MACHINE_NOT_FOUND","Fallback")).getDetail());
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void catalogsUseCodeKeysAndContainNoSentenceDerivedDetailKeys() {
        var bundle = ResourceBundle.getBundle("messages",Locale.ROOT,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
        assertTrue(bundle.containsKey("error.validation.message"));
        assertTrue(bundle.containsKey("error.machine-not-found.message"));
        assertTrue(bundle.keySet().stream().noneMatch(key -> key.startsWith("detail.")));
    }

    private org.springframework.http.ProblemDetail problem(ApplicationError error) {
        return ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(error);
    }

    @Test
    void domainGuardEmitsTheSameStableKeyInBothLocales() {
        for (var locale : java.util.List.of(Locale.ENGLISH, Locale.forLanguageTag("es"))) {
            LocaleContextHolder.setLocale(locale);
            var exception = assertThrows(IllegalArgumentException.class, () ->
                    new com.molinex.platform.assets.domain.model.aggregates.MaintenanceRecord(
                            null, null, null, null, null, null, null, null));
            assertEquals("validation.maintenance-record.machine-id.required", exception.getMessage());
        }
    }

    @Test
    void restBoundaryTranslatesTheActualDomainGuardWithoutLocalizingTheDomain() {
        var exception = assertThrows(IllegalArgumentException.class, () ->
                new com.molinex.platform.assets.domain.model.aggregates.MaintenanceRecord(
                        null, null, null, null, null, null, null, null));
        var handler = new com.molinex.platform.shared.interfaces.rest.GlobalExceptionHandler();
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        var english = handler.handleIllegalArgumentException(exception).getBody();
        assertNotNull(english);
        assertEquals("machineId is required", english.getProperties().get("details"));
        LocaleContextHolder.setLocale(Locale.forLanguageTag("es"));
        var spanish = handler.handleIllegalArgumentException(exception).getBody();
        assertNotNull(spanish);
        assertEquals("El identificador de la máquina es obligatorio", spanish.getProperties().get("details"));
        assertEquals("Validación fallida", spanish.getDetail());
        assertEquals(400, spanish.getStatus());
    }

    @Test
    void nullDomainArgumentsAreValidationErrorsRatherThanUnexpectedNullPointers() {
        var exception = assertThrows(IllegalArgumentException.class, () ->
                new com.molinex.platform.production.domain.model.valueobjects.BatchRegistrationDateTime(null));
        assertEquals("validation.production-batch.registered-at.required", exception.getMessage());
        LocaleContextHolder.setLocale(Locale.forLanguageTag("es"));
        var body = new com.molinex.platform.shared.interfaces.rest.GlobalExceptionHandler()
                .handleIllegalArgumentException(exception).getBody();
        assertNotNull(body);
        assertEquals(400, body.getStatus());
        assertEquals("La fecha de registro del lote es obligatoria", body.getProperties().get("details"));
    }

    @Test
    void everyDomainGuardKeyExistsInBothCatalogsAndTheDomainHasNoLocaleDependency() throws Exception {
        var english = catalog("messages.properties");
        var spanish = catalog("messages_es.properties");
        var keys = java.util.regex.Pattern.compile("throw new (?:IllegalArgumentException|IllegalStateException)\\(\"([^\"]+)\"\\)");
        int checked = 0;
        try (var files = java.nio.file.Files.walk(java.nio.file.Path.of("src/main/java/com/molinex/platform"))) {
            for (var file : files.filter(p -> p.toString().endsWith(".java") && p.toString().contains("domain")).toList()) {
                var source = java.nio.file.Files.readString(file);
                assertFalse(source.contains("ResourceBundle"), file.toString());
                assertFalse(source.contains("LocaleContextHolder"), file.toString());
                var matcher = keys.matcher(source);
                while (matcher.find()) {
                    var key = matcher.group(1);
                    assertTrue(key.startsWith("validation."), file + ": " + key);
                    assertTrue(english.containsKey(key), "Missing English key: " + key);
                    assertTrue(spanish.containsKey(key), "Missing Spanish key: " + key);
                    checked++;
                }
            }
        }
        assertTrue(checked > 0, "The check must inspect domain guards");
    }

    @Test
    void jakartaConstraintKeysResolveThroughValidationMessagesInBothLocales() throws Exception {
        var english = catalog("ValidationMessages.properties");
        var spanish = catalog("ValidationMessages_es.properties");
        var keys = java.util.regex.Pattern.compile("message\\s*=\\s*\"\\{([^}]+)\\}\"");
        try (var files = java.nio.file.Files.walk(java.nio.file.Path.of("src/main/java/com/molinex/platform"))) {
            for (var file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                var matcher = keys.matcher(java.nio.file.Files.readString(file));
                while (matcher.find()) {
                    assertTrue(english.containsKey(matcher.group(1)), file.toString());
                    assertTrue(spanish.containsKey(matcher.group(1)), file.toString());
                }
            }
        }
    }

    private java.util.Properties catalog(String filename) throws Exception {
        var values = new java.util.Properties();
        try (var reader = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("src/main/resources", filename))) {
            values.load(reader);
        }
        return values;
    }
}

