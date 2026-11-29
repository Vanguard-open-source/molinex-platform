package com.molinex.platform.intelligence.domain.model.valueobjects;
public record EvaluationCriterion(MeasurementValue minimum, MeasurementValue maximum) {
    public EvaluationCriterion {
        if (minimum == null || maximum == null || minimum.value().compareTo(maximum.value()) > 0)
            throw new IllegalArgumentException("validation.evaluation-criterion.range.invalid");
    }
    public boolean isViolatedBy(MeasurementValue value) {
        return value.value().compareTo(minimum.value()) < 0 || value.value().compareTo(maximum.value()) > 0;
    }
}

