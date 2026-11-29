package com.molinex.platform.intelligence.domain.model.valueobjects;
public record EvaluationRule(EvaluationCriterion criterion, AlertPriority priority,
                             String recommendation, boolean attentionRequired) {
    public EvaluationRule {
        if (criterion == null) throw new IllegalArgumentException("validation.evaluation-rule.criterion.required"); if (priority == null) throw new IllegalArgumentException("validation.evaluation-rule.priority.required");
        if (recommendation == null || recommendation.isBlank() || recommendation.length() > 1000)
            throw new IllegalArgumentException("validation.evaluation-rule.recommendation.required");
    }
}

