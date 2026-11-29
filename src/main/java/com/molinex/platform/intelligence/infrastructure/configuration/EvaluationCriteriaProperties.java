package com.molinex.platform.intelligence.infrastructure.configuration;
import com.molinex.platform.intelligence.application.outboundservices.EvaluationCriterionProvider;
import com.molinex.platform.intelligence.domain.model.valueobjects.*;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.*;

@Component
@ConfigurationProperties(prefix = "molinex.intelligence")
public class EvaluationCriteriaProperties implements EvaluationCriterionProvider {
    private List<Rule> rules = new ArrayList<>();
    public List<Rule> getRules() { return rules; }
    public void setRules(List<Rule> rules) {
        this.rules = new ArrayList<>(rules);
        var identities = new HashSet<String>();
        for (var rule : rules) {
            rule.toDomain();
            var identity = rule.machineId + ":" + rule.variableName;
            if (!identities.add(identity)) throw new IllegalArgumentException("validation.evaluation-criterion.duplicate");
        }
    }
    public Optional<EvaluationRule> forMeasurement(MachineId machine, OperationalMeasurement measurement) {
        var candidates = rules.stream().filter(rule -> rule.variableName.equals(measurement.variable().value()))
                .filter(rule -> rule.machineId == null || rule.machineId.equals(machine.value()))
                .sorted(Comparator.comparing(rule -> rule.machineId == null)).toList();
        if (candidates.isEmpty()) return Optional.empty();
        var rule = candidates.getFirst();
        if (!rule.unitSymbol.equals(measurement.unit().value()))
            throw new IllegalArgumentException("validation.operational-reading.unit.mismatch");
        return Optional.of(rule.toDomain());
    }
    public static class Rule {
        private Long machineId;
        private String variableName;
        private String unitSymbol;
        private BigDecimal minimum;
        private BigDecimal maximum;
        private AlertPriority priority = AlertPriority.MEDIUM;
        private String recommendation;
        private boolean attentionRequired = true;
        public EvaluationRule toDomain() {
            if (machineId != null) new MachineId(machineId);
            new VariableName(variableName); new UnitSymbol(unitSymbol);
            return new EvaluationRule(new EvaluationCriterion(new MeasurementValue(minimum), new MeasurementValue(maximum)),
                    priority, recommendation, attentionRequired);
        }
        public Long getMachineId() { return machineId; } public void setMachineId(Long v) { machineId = v; }
        public String getVariableName() { return variableName; } public void setVariableName(String v) { variableName = v; }
        public String getUnitSymbol() { return unitSymbol; } public void setUnitSymbol(String v) { unitSymbol = v; }
        public BigDecimal getMinimum() { return minimum; } public void setMinimum(BigDecimal v) { minimum = v; }
        public BigDecimal getMaximum() { return maximum; } public void setMaximum(BigDecimal v) { maximum = v; }
        public AlertPriority getPriority() { return priority; } public void setPriority(AlertPriority v) { priority = v; }
        public String getRecommendation() { return recommendation; } public void setRecommendation(String v) { recommendation = v; }
        public boolean isAttentionRequired() { return attentionRequired; } public void setAttentionRequired(boolean v) { attentionRequired = v; }
    }
}
