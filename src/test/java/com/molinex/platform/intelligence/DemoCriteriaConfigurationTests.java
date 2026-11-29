package com.molinex.platform.intelligence;

import com.molinex.platform.intelligence.domain.model.aggregates.OperationalReading;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import com.molinex.platform.intelligence.domain.services.AnomalyDetectionService;
import com.molinex.platform.intelligence.infrastructure.configuration.EvaluationCriteriaProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class DemoCriteriaConfigurationTests {
    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(EvaluationCriteriaProperties.class)
    static class CriteriaConfiguration {}

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(CriteriaConfiguration.class);

    private OperationalMeasurement measurement(String value, String unit) {
        return new OperationalMeasurement(new VariableName("temperature"),
                new MeasurementValue(new BigDecimal(value)), new UnitSymbol(unit));
    }

    @Test void demoProfileIsOptInAndHasNoImplicitRulesInDevelopment() {
        runner.withPropertyValues("spring.profiles.active=dev").run(context -> {
            assertNull(context.getStartupFailure());
            assertTrue(context.getBean(EvaluationCriteriaProperties.class).getRules().isEmpty());
            assertNull(context.getEnvironment().getProperty("molinex.notifications.url"));
        });
    }

    @Test void explicitDemoBindsIllustrativeCriteriaAndExternalNotificationSettings() {
        runner.withPropertyValues("spring.profiles.active=demo",
                "DEMO_NOTIFICATIONS_URL=http://127.0.0.1:8091/alerts",
                "DEMO_NOTIFICATIONS_TOKEN=public-test-fixture-only-credential").run(context -> {
            assertNull(context.getStartupFailure());
            var criteria = context.getBean(EvaluationCriteriaProperties.class);
            var machine = new MachineId(1L);
            var rule = criteria.forMeasurement(machine, measurement("40", "C")).orElseThrow();
            assertTrue(rule.recommendation().startsWith("DEMO:"));
            var detection = new AnomalyDetectionService();
            for (var value : List.of("0", "40", "80"))
                assertTrue(detection.detect(new OperationalReading(new OperationalReadingId(1L), machine,
                        measurement(value, "C"), Instant.now()), rule).isEmpty());
            assertTrue(detection.detect(new OperationalReading(new OperationalReadingId(2L), machine,
                    measurement("85", "C"), Instant.now()), rule).isPresent());
            assertThrows(IllegalArgumentException.class, () -> criteria.forMeasurement(machine, measurement("40", "F")));
            assertEquals("http://127.0.0.1:8091/alerts", context.getEnvironment().getProperty("molinex.notifications.url"));
            assertEquals("public-test-fixture-only-credential", context.getEnvironment().getProperty("molinex.notifications.bearer-token"));
        });
    }

    private EvaluationCriteriaProperties.Rule rule(Long machine, String maximum) {
        var rule = new EvaluationCriteriaProperties.Rule();
        rule.setMachineId(machine);
        rule.setVariableName("temperature");
        rule.setUnitSymbol("C");
        rule.setMinimum(BigDecimal.ZERO);
        rule.setMaximum(new BigDecimal(maximum));
        rule.setRecommendation("DEMO: inspect cooling");
        return rule;
    }

    @Test void machineSpecificRuleTakesPrecedenceAndUnknownVariableHasNoRule() {
        var criteria = new EvaluationCriteriaProperties();
        criteria.setRules(List.of(rule(null, "80"), rule(1L, "60")));
        assertTrue(criteria.forMeasurement(new MachineId(1L), measurement("70", "C"))
                .orElseThrow().criterion().isViolatedBy(new MeasurementValue(new BigDecimal("70"))));
        assertFalse(criteria.forMeasurement(new MachineId(2L), measurement("70", "C"))
                .orElseThrow().criterion().isViolatedBy(new MeasurementValue(new BigDecimal("70"))));
        assertTrue(criteria.forMeasurement(new MachineId(1L), new OperationalMeasurement(new VariableName("pressure"),
                new MeasurementValue(BigDecimal.ONE), new UnitSymbol("bar"))).isEmpty());
    }

    @Test void duplicateAndInvertedRulesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluationCriteriaProperties()
                .setRules(List.of(rule(null, "80"), rule(null, "90"))));
        assertThrows(IllegalArgumentException.class, () -> new EvaluationCriteriaProperties()
                .setRules(List.of(rule(null, "-1"))));
    }
}
