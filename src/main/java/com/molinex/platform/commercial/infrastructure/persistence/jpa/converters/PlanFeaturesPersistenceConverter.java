package com.molinex.platform.commercial.infrastructure.persistence.jpa.converters;
import com.molinex.platform.commercial.domain.model.valueobjects.PlanFeature;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.*;
import java.util.stream.Collectors;

@Converter
public class PlanFeaturesPersistenceConverter implements AttributeConverter<Set<PlanFeature>, String> {
    public String convertToDatabaseColumn(Set<PlanFeature> values) {
        return values == null ? null : values.stream().sorted().map(Enum::name).collect(Collectors.joining(","));
    }
    public Set<PlanFeature> convertToEntityAttribute(String value) {
        return value == null || value.isBlank() ? Set.of() : Arrays.stream(value.split(","))
                .map(PlanFeature::valueOf).collect(Collectors.toUnmodifiableSet());
    }
}

